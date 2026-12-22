<?php
declare(strict_types=1);

/**
 * Hingoli Connect — Firebase Realtime Database Live Offload & Custom Token Minting
 *
 * Offloads high-frequency real-time paths from PHP-FPM/MySQL polling to Firebase RTDB:
 *   - /hc_live/captains/{partnerId}   Live Auto/Cab/Tempo GPS pins (no PII!)
 *   - /hc_live/calls/{callId}         Instant WebRTC SDP + ICE signaling (<100ms)
 *   - /hc_live/rides/{bookingId}      Instant ride status updates for Consumer map
 *
 * All RTDB writes from PHP are best-effort (2s connect / 3s total timeout) so MySQL stays
 * authoritative and existing Play Store builds remain 100% compatible via REST fallback.
 */

function hc_rtdb_base_url(): string {
    $cfg = function_exists('hingoli_load_raw_secrets') ? hingoli_load_raw_secrets() : [];
    $url = trim((string)($cfg['firebase_rtdb_url'] ?? 'https://hellohingoliapp-default-rtdb.asia-southeast1.firebasedatabase.app'));
    return rtrim($url, '/');
}

function hc_rtdb_service_account(): ?array {
    static $cached = false;
    if ($cached !== false) return $cached ?: null;
    $cfg = function_exists('hingoli_load_raw_secrets') ? hingoli_load_raw_secrets() : [];
    $path = (string)($cfg['firebase_sa_path'] ?? '/etc/hingoliconnect/firebase-service-account.json');
    if (!is_file($path)) {
        $cached = null;
        return null;
    }
    $sa = json_decode((string)file_get_contents($path), true);
    $cached = (is_array($sa) && !empty($sa['client_email']) && !empty($sa['private_key'])) ? $sa : null;
    return $cached;
}

function hc_rtdb_b64url(string $data): string {
    return rtrim(strtr(base64_encode($data), '+/', '-_'), '=');
}

/**
 * Mint a Firebase Custom Auth Token (RS256, 1-hour expiry) locally with zero network call.
 */
function hc_firebase_custom_token(string $uid, array $claims = []): ?string {
    $sa = hc_rtdb_service_account();
    if (!$sa) return null;
    $pkey = openssl_pkey_get_private((string)$sa['private_key']);
    if (!$pkey) return null;

    $now = time();
    $header = hc_rtdb_b64url((string)json_encode(['alg' => 'RS256', 'typ' => 'JWT']));
    $payload = [
        'iss' => $sa['client_email'],
        'sub' => $sa['client_email'],
        'aud' => 'https://identitytoolkit.googleapis.com/google.identity.identitytoolkit.v1.IdentityToolkit',
        'iat' => $now,
        'exp' => $now + 3600,
        'uid' => $uid,
    ];
    if (!empty($claims)) {
        $payload['claims'] = $claims;
    }
    $body = hc_rtdb_b64url((string)json_encode($payload));
    $sig = '';
    if (!openssl_sign("$header.$body", $sig, $pkey, OPENSSL_ALGO_SHA256)) {
        return null;
    }
    return "$header.$body." . hc_rtdb_b64url($sig);
}

/**
 * Cached Google OAuth2 access token scoped strictly for Firebase RTDB REST calls.
 */
function hc_rtdb_access_token(): ?string {
    $cacheFile = '/tmp/hc_rtdb_oauth_tok.json';
    if (is_file($cacheFile)) {
        $cached = json_decode((string)file_get_contents($cacheFile), true);
        if (is_array($cached) && !empty($cached['token']) && ($cached['exp'] ?? 0) > time() + 180) {
            return (string)$cached['token'];
        }
    }
    $sa = hc_rtdb_service_account();
    if (!$sa) return null;
    $pkey = openssl_pkey_get_private((string)$sa['private_key']);
    if (!$pkey) return null;

    $now = time();
    $h = hc_rtdb_b64url((string)json_encode(['alg' => 'RS256', 'typ' => 'JWT']));
    $c = hc_rtdb_b64url((string)json_encode([
        'iss' => $sa['client_email'],
        'sub' => $sa['client_email'],
        'aud' => 'https://oauth2.googleapis.com/token',
        'iat' => $now,
        'exp' => $now + 3600,
        'scope' => 'https://www.googleapis.com/auth/firebase.database https://www.googleapis.com/auth/userinfo.email',
    ]));
    $sig = '';
    if (!openssl_sign("$h.$c", $sig, $pkey, OPENSSL_ALGO_SHA256)) return null;
    $jwt = "$h.$c." . hc_rtdb_b64url($sig);

    $ch = curl_init('https://oauth2.googleapis.com/token');
    curl_setopt_array($ch, [
        CURLOPT_POST => true,
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_CONNECTTIMEOUT => 2,
        CURLOPT_TIMEOUT => 4,
        CURLOPT_POSTFIELDS => http_build_query([
            'grant_type' => 'urn:ietf:params:oauth:grant-type:jwt-bearer',
            'assertion' => $jwt,
        ]),
    ]);
    $raw = curl_exec($ch);
    $code = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);
    if ($code !== 200) return null;
    $res = json_decode((string)$raw, true);
    $tok = (string)($res['access_token'] ?? '');
    if ($tok === '') return null;
    $exp = $now + (int)($res['expires_in'] ?? 3600);
    @file_put_contents($cacheFile, json_encode(['token' => $tok, 'exp' => $exp]), LOCK_EX);
    @chmod($cacheFile, 0600);
    return $tok;
}

/**
 * Low-level best-effort RTDB REST call. Returns true on HTTP 2xx.
 */
function hc_rtdb_request(string $method, string $path, $data = null): bool {
    $tok = hc_rtdb_access_token();
    if (!$tok) return false;
    $cleanPath = ltrim($path, '/');
    $url = hc_rtdb_base_url() . '/' . $cleanPath . '.json';
    $ch = curl_init($url);
    $opts = [
        CURLOPT_CUSTOMREQUEST => strtoupper($method),
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_CONNECTTIMEOUT => 2,
        CURLOPT_TIMEOUT => 3,
        CURLOPT_HTTPHEADER => [
            'Authorization: Bearer ' . $tok,
            'Content-Type: application/json',
        ],
    ];
    if ($data !== null && strtoupper($method) !== 'DELETE' && strtoupper($method) !== 'GET') {
        $opts[CURLOPT_POSTFIELDS] = json_encode($data, JSON_UNESCAPED_UNICODE);
    }
    curl_setopt_array($ch, $opts);
    curl_exec($ch);
    $code = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);
    return $code >= 200 && $code < 300;
}

function hc_rtdb_sync_call(int $callId, array $payload): void {
    if ($callId <= 0) return;
    $payload['updated_at'] = (int)(microtime(true) * 1000);
    try {
        hc_rtdb_request('PATCH', "hc_live/calls/$callId", $payload);
    } catch (Throwable $ignore) {}
}

function hc_rtdb_sync_incoming_call(string $calleeType, int $calleeId, int $callId, ?array $payload): void {
    if ($calleeId <= 0 || $callId <= 0) return;
    $bucket = ($calleeType === 'partner') ? 'partner_incoming_calls' : 'user_incoming_calls';
    try {
        if ($payload === null) {
            hc_rtdb_request('DELETE', "hc_live/$bucket/$calleeId/$callId");
        } else {
            $payload['updated_at'] = (int)(microtime(true) * 1000);
            hc_rtdb_request('PUT', "hc_live/$bucket/$calleeId/$callId", $payload);
        }
    } catch (Throwable $ignore) {}
}

function hc_rtdb_sync_ride(int $bookingId, array $payload): void {
    if ($bookingId <= 0) return;
    $payload['updated_at'] = (int)(microtime(true) * 1000);
    try {
        hc_rtdb_request('PATCH', "hc_live/rides/$bookingId", $payload);
    } catch (Throwable $ignore) {}
}

function hc_rtdb_sync_captain(int $partnerId, ?array $payload): void {
    if ($partnerId <= 0) return;
    try {
        if ($payload === null) {
            hc_rtdb_request('DELETE', "hc_live/captains/$partnerId");
        } else {
            $payload['updated_at'] = (int)(microtime(true) * 1000);
            hc_rtdb_request('PUT', "hc_live/captains/$partnerId", $payload);
        }
    } catch (Throwable $ignore) {}
}

function hc_rtdb_get(string $path): ?array {
    $tok = hc_rtdb_access_token();
    if (!$tok) return null;
    $url = hc_rtdb_base_url() . '/' . ltrim($path, '/') . '.json';
    $ch = curl_init($url);
    curl_setopt_array($ch, [
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_CONNECTTIMEOUT => 2,
        CURLOPT_TIMEOUT => 3,
        CURLOPT_HTTPHEADER => ['Authorization: Bearer ' . $tok],
    ]);
    $raw = curl_exec($ch);
    $code = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);
    if ($code < 200 || $code >= 300) return null;
    $dec = json_decode((string)$raw, true);
    return is_array($dec) ? $dec : null;
}

function hc_rtdb_sync_chat_event(int $threadId, int $partnerId, int $userId, array $msg, string $lastMessage, string $lastSender): void {
    if ($threadId <= 0) return;
    $nowMs = (int)(microtime(true) * 1000);
    $msgId = (int)($msg['message_id'] ?? 0);
    try {
        hc_rtdb_request('PATCH', "hc_live/chats/$threadId/meta", [
            'thread_id' => $threadId,
            'partner_id' => (string)$partnerId,
            'user_id' => (string)$userId,
            'last_message' => mb_substr($lastMessage, 0, 200),
            'last_sender' => $lastSender,
            'updated_at' => $nowMs,
        ]);
        if ($msgId > 0) {
            $msg['created_at_ms'] = $nowMs;
            hc_rtdb_request('PUT', "hc_live/chats/$threadId/messages/$msgId", $msg);
        }
        $summary = [
            'thread_id' => $threadId,
            'last_message' => mb_substr($lastMessage, 0, 200),
            'last_sender' => $lastSender,
            'updated_at' => $nowMs,
        ];
        if ($partnerId > 0) {
            hc_rtdb_request('PATCH', "hc_live/partner_threads/$partnerId/$threadId", $summary);
        }
        if ($userId > 0) {
            hc_rtdb_request('PATCH', "hc_live/user_threads/$userId/$threadId", $summary);
        }
    } catch (Throwable $ignore) {}
}

function hc_rtdb_sync_ride_offer(string $vehicleCategory, int $bookingId, ?array $payload): void {
    $cat = trim($vehicleCategory);
    if ($cat === '' || $bookingId <= 0) return;
    try {
        if ($payload === null) {
            hc_rtdb_request('DELETE', "hc_live/ride_offers/$cat/$bookingId");
        } else {
            $payload['updated_at'] = (int)(microtime(true) * 1000);
            hc_rtdb_request('PUT', "hc_live/ride_offers/$cat/$bookingId", $payload);
        }
    } catch (Throwable $ignore) {}
}

function hc_rtdb_sync_delivery_offer(int $orderId, ?array $payload): void {
    if ($orderId <= 0) return;
    try {
        if ($payload === null) {
            hc_rtdb_request('DELETE', "hc_live/delivery_offers/$orderId");
        } else {
            $payload['updated_at'] = (int)(microtime(true) * 1000);
            hc_rtdb_request('PUT', "hc_live/delivery_offers/$orderId", $payload);
        }
    } catch (Throwable $ignore) {}
}

function hc_rtdb_sync_print_offer(int $orderId, ?array $payload): void {
    if ($orderId <= 0) return;
    try {
        if ($payload === null) {
            hc_rtdb_request('DELETE', "hc_live/print_offers/$orderId");
        } else {
            $payload['updated_at'] = (int)(microtime(true) * 1000);
            hc_rtdb_request('PUT', "hc_live/print_offers/$orderId", $payload);
        }
    } catch (Throwable $ignore) {}
}

/**
 * POST /api/v1/firebase/custom-token
 * Authenticates Consumer JWT or Partner JWT and returns a 1-hour Firebase Custom Token
 * scoped with {hc_type: 'customer'|'partner', hc_id: '<id>'}.
 */
function handleFirebaseCustomTokenEndpoint(string $method): void {
    if ($method !== 'POST' && $method !== 'GET') {
        errorResponse('Method not allowed', 405);
    }
    $jwt = getAuthUser();
    if (!$jwt || ($jwt['type'] ?? 'access') === 'refresh') {
        errorResponse('Unauthorized', 401);
    }
    $isPartner = ($jwt['scope'] ?? '') === 'partner';
    $hcType = $isPartner ? 'partner' : 'customer';
    $hcId = $isPartner ? (int)($jwt['partner_id'] ?? 0) : (int)($jwt['user_id'] ?? 0);
    if ($hcId <= 0) {
        errorResponse('Invalid token identity', 401);
    }
    $uid = "{$hcType}_{$hcId}";
    $claims = [
        'hc_type' => $hcType,
        'hc_id' => (string)$hcId,
    ];
    if ($isPartner) {
        try {
            $db = getDB();
            $sup = function_exists('hc_support_chat_config') ? hc_support_chat_config($db) : ['partner_id' => 0, 'phone' => ''];
            $pPhone = trim((string)($jwt['phone'] ?? ''));
            if ($sup['partner_id'] > 0 && ($hcId === $sup['partner_id'] || ($sup['phone'] !== '' && $pPhone === $sup['phone']))) {
                $claims['support_partner_id'] = (string)$sup['partner_id'];
            }
        } catch (Throwable $ignore) {}
    }
    $token = hc_firebase_custom_token($uid, $claims);
    if (!$token) {
        errorResponse('Firebase auth unavailable', 503);
    }
    successResponse([
        'custom_token' => $token,
        'uid' => $uid,
        'hc_type' => $hcType,
        'hc_id' => $hcId,
        'rtdb_url' => hc_rtdb_base_url(),
        'expires_in' => 3600,
    ]);
}
