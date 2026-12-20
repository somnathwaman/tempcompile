<?php
declare(strict_types=1);

/**
 * Hingoli Connect FCM HTTP v1 Push Helper
 * Sends high-priority data/notification pushes via Google Firebase Cloud Messaging v1
 * so both apps operate with near-zero background polling.
 *
 * Service Account path: /etc/hingoliconnect/firebase-service-account.json (OUTSIDE web root, 0640).
 */

function hc_fcm_access_token(): ?array {
    $secrets = function_exists('hingoli_load_raw_secrets') ? hingoli_load_raw_secrets() : [];
    $saPath = (string)($secrets['firebase_sa_path'] ?? '/etc/hingoliconnect/firebase-service-account.json');
    if (!is_readable($saPath)) {
        error_log("FCM v1: service account unreadable at $saPath");
        return null;
    }
    $sa = json_decode((string)file_get_contents($saPath), true);
    if (!$sa || empty($sa['project_id']) || empty($sa['client_email']) || empty($sa['private_key'])) {
        error_log('FCM v1: invalid service account JSON');
        return null;
    }

    // Reuse cached OAuth2 token across PHP-FPM requests (~55 min TTL)
    $cacheFile = sys_get_temp_dir() . '/hc_fcm_v1_tok.json';
    if (is_readable($cacheFile)) {
        $cached = json_decode((string)file_get_contents($cacheFile), true);
        if ($cached && !empty($cached['access_token']) && ($cached['expires_at'] ?? 0) > time() + 180) {
            return ['project_id' => $sa['project_id'], 'token' => $cached['access_token']];
        }
    }

    $now = time();
    $b64url = fn(string $s): string => rtrim(strtr(base64_encode($s), '+/', '-_'), '=');
    $header = $b64url(json_encode(['alg' => 'RS256', 'typ' => 'JWT']));
    $claims = $b64url(json_encode([
        'iss' => $sa['client_email'],
        'scope' => 'https://www.googleapis.com/auth/firebase.messaging',
        'aud' => 'https://oauth2.googleapis.com/token',
        'iat' => $now,
        'exp' => $now + 3600,
    ]));
    $input = $header . '.' . $claims;
    $privKey = openssl_pkey_get_private($sa['private_key']);
    if (!$privKey) {
        error_log('FCM v1: failed to parse private key');
        return null;
    }
    openssl_sign($input, $sig, $privKey, OPENSSL_ALGO_SHA256);
    $assertion = $input . '.' . $b64url($sig);

    $ch = curl_init('https://oauth2.googleapis.com/token');
    curl_setopt_array($ch, [
        CURLOPT_POST => true,
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_CONNECTTIMEOUT => 3,
        CURLOPT_TIMEOUT => 5,
        CURLOPT_HTTPHEADER => ['Content-Type: application/x-www-form-urlencoded'],
        CURLOPT_POSTFIELDS => http_build_query([
            'grant_type' => 'urn:ietf:params:oauth:grant-type:jwt-bearer',
            'assertion' => $assertion,
        ]),
    ]);
    $raw = curl_exec($ch);
    $code = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);

    if ($code !== 200 || !$raw) {
        error_log("FCM v1 token exchange failed: HTTP $code");
        return null;
    }
    $tok = json_decode((string)$raw, true);
    if (empty($tok['access_token'])) return null;

    $expiresAt = $now + (int)($tok['expires_in'] ?? 3600);
    @file_put_contents($cacheFile, json_encode(['access_token' => $tok['access_token'], 'expires_at' => $expiresAt]), LOCK_EX);
    @chmod($cacheFile, 0600);

    return ['project_id' => $sa['project_id'], 'token' => $tok['access_token']];
}

/**
 * Send a high-priority FCM HTTP v1 message.
 * All $data values are cast to strings as required by FCM v1.
 */
function sendFcmNotification(string $fcmToken, string $title, string $body, array $data = [], bool $dataOnly = true): bool {
    $fcmToken = trim($fcmToken);
    if ($fcmToken === '') return false;

    $auth = hc_fcm_access_token();
    if (!$auth) return false;

    $strData = [
        'title' => $title,
        'body' => $body,
    ];
    foreach ($data as $k => $v) {
        if ($v === null) continue;
        $strData[(string)$k] = is_bool($v) ? ($v ? 'true' : 'false') : (string)$v;
    }

    $message = [
        'token' => $fcmToken,
        'data' => $strData,
        'android' => [
            'priority' => 'HIGH',
            'ttl' => '60s',
        ],
    ];
    if (!$dataOnly) {
        $message['notification'] = ['title' => $title, 'body' => $body];
        $chId = (string)($data['channel_id'] ?? 'chat_notifications');
        $message['android']['notification'] = ['sound' => 'default', 'channel_id' => $chId];
    }

    $url = 'https://fcm.googleapis.com/v1/projects/' . $auth['project_id'] . '/messages:send';
    $ch = curl_init($url);
    curl_setopt_array($ch, [
        CURLOPT_POST => true,
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_CONNECTTIMEOUT => 3,
        CURLOPT_TIMEOUT => 5,
        CURLOPT_HTTPHEADER => [
            'Authorization: Bearer ' . $auth['token'],
            'Content-Type: application/json',
        ],
        CURLOPT_POSTFIELDS => json_encode(['message' => $message]),
    ]);
    $raw = curl_exec($ch);
    $code = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);

    if ($code >= 200 && $code < 300) {
        return true;
    }
    $errStr = (string)$raw;
    error_log("FCM v1 send failed HTTP $code: " . substr($errStr, 0, 200));
    if ($code === 404 || str_contains($errStr, 'UNREGISTERED') || str_contains($errStr, 'NotRegistered')) {
        try {
            $db = getDB();
            $db->prepare("UPDATE partner_profiles SET fcm_token = NULL WHERE fcm_token = ?")->execute([$fcmToken]);
            $db->prepare("DELETE FROM user_fcm_tokens WHERE fcm_token = ?")->execute([$fcmToken]);
        } catch (Throwable $ignore) {}
    }
    return false;
}

/**
 * Push to all registered FCM tokens belonging to a consumer user_id.
 */
function hc_push_to_user(PDO $db, int $userId, string $title, string $body, array $data = [], bool $dataOnly = false): int {
    if ($userId <= 0) return 0;
    try {
        $stmt = $db->prepare("SELECT fcm_token FROM user_fcm_tokens WHERE user_id = ? AND fcm_token IS NOT NULL AND fcm_token != '' ORDER BY updated_at DESC LIMIT 3");
        $stmt->execute([$userId]);
        $sent = 0;
        foreach ($stmt->fetchAll(PDO::FETCH_COLUMN) as $tok) {
            if (sendFcmNotification((string)$tok, $title, $body, $data, $dataOnly)) $sent++;
        }
        return $sent;
    } catch (Throwable $e) {
        error_log('hc_push_to_user err: ' . $e->getMessage());
        return 0;
    }
}

/**
 * Send a high-priority data-only FCM HTTP v1 message to multiple tokens in parallel (curl_multi).
 * Used for instant ride_taken / dismissal broadcasts without blocking the accepting driver.
 */
function hc_broadcast_fcm_data(array $tokens, string $title, string $body, array $data = []): int {
    $cleanTokens = [];
    foreach ($tokens as $t) {
        $t = trim((string)$t);
        if ($t !== '') $cleanTokens[$t] = true;
    }
    $uniqueTokens = array_keys($cleanTokens);
    if (empty($uniqueTokens)) return 0;

    $auth = hc_fcm_access_token();
    if (!$auth) return 0;

    $strData = [
        'title' => $title,
        'body' => $body,
    ];
    foreach ($data as $k => $v) {
        if ($v === null) continue;
        $strData[(string)$k] = is_bool($v) ? ($v ? 'true' : 'false') : (string)$v;
    }

    $url = 'https://fcm.googleapis.com/v1/projects/' . $auth['project_id'] . '/messages:send';
    $headers = [
        'Authorization: Bearer ' . $auth['token'],
        'Content-Type: application/json',
    ];

    $mh = curl_multi_init();
    $handles = [];
    foreach ($uniqueTokens as $tok) {
        $ch = curl_init($url);
        $payload = json_encode([
            'message' => [
                'token' => $tok,
                'data' => $strData,
                'android' => [
                    'priority' => 'HIGH',
                    'ttl' => '30s',
                ],
            ],
        ]);
        curl_setopt_array($ch, [
            CURLOPT_POST => true,
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_CONNECTTIMEOUT => 3,
            CURLOPT_TIMEOUT => 5,
            CURLOPT_HTTPHEADER => $headers,
            CURLOPT_POSTFIELDS => $payload,
        ]);
        curl_multi_add_handle($mh, $ch);
        $handles[$tok] = $ch;
    }

    $running = null;
    do {
        $status = curl_multi_exec($mh, $running);
        if ($running) {
            curl_multi_select($mh, 0.2);
        }
    } while ($running > 0 && $status === CURLM_OK);

    $sent = 0;
    $deadTokens = [];
    foreach ($handles as $tok => $ch) {
        $code = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
        $raw = (string)curl_multi_getcontent($ch);
        if ($code >= 200 && $code < 300) {
            $sent++;
        } elseif ($code === 404 || str_contains($raw, 'UNREGISTERED') || str_contains($raw, 'NotRegistered')) {
            $deadTokens[] = $tok;
        }
        curl_multi_remove_handle($mh, $ch);
        curl_close($ch);
    }
    curl_multi_close($mh);

    if (!empty($deadTokens)) {
        try {
            $db = getDB();
            $delP = $db->prepare("UPDATE partner_profiles SET fcm_token = NULL WHERE fcm_token = ?");
            $delU = $db->prepare("DELETE FROM user_fcm_tokens WHERE fcm_token = ?");
            foreach ($deadTokens as $dt) {
                $delP->execute([$dt]);
                $delU->execute([$dt]);
            }
        } catch (Throwable $ignore) {}
    }

    return $sent;
}

/**
 * Push to a specific partner's device token.
 */
function hc_push_to_partner(PDO $db, int $partnerId, string $title, string $body, array $data = [], bool $dataOnly = true): bool {
    if ($partnerId <= 0) return false;
    try {
        $stmt = $db->prepare("SELECT fcm_token FROM partner_profiles WHERE partner_id = ? LIMIT 1");
        $stmt->execute([$partnerId]);
        $tok = (string)($stmt->fetchColumn() ?: '');
        if ($tok === '') return false;
        return sendFcmNotification($tok, $title, $body, $data, $dataOnly);
    } catch (Throwable $e) {
        error_log('hc_push_to_partner err: ' . $e->getMessage());
        return false;
    }
}
