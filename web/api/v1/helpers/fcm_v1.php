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
            $db->prepare("DELETE FROM partner_fcm_tokens WHERE fcm_token = ?")->execute([$fcmToken]);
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
        $tokens = $stmt->fetchAll(PDO::FETCH_COLUMN) ?: [];
        if (empty($tokens)) return 0;
        return hc_broadcast_fcm_data($tokens, $title, $body, $data, $dataOnly);
    } catch (Throwable $e) {
        error_log('hc_push_to_user err: ' . $e->getMessage());
        return 0;
    }
}

/**
 * Send a high-priority FCM HTTP v1 message to multiple tokens in parallel (curl_multi).
 * Used for instant ride_taken / dismissal broadcasts and multi-device user pushes without blocking PHP-FPM.
 */
function hc_broadcast_fcm_data(array $tokens, string $title, string $body, array $data = [], bool $dataOnly = true): int {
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
        $msg = [
            'token' => $tok,
            'data' => $strData,
            'android' => [
                'priority' => 'HIGH',
                'ttl' => $dataOnly ? '30s' : '60s',
            ],
        ];
        if (!$dataOnly) {
            $msg['notification'] = ['title' => $title, 'body' => $body];
            $chId = (string)($data['channel_id'] ?? 'chat_notifications');
            $msg['android']['notification'] = ['sound' => 'default', 'channel_id' => $chId];
        }
        $payload = json_encode(['message' => $msg]);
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
            $delPT = $db->prepare("DELETE FROM partner_fcm_tokens WHERE fcm_token = ?");
            $delP = $db->prepare("UPDATE partner_profiles SET fcm_token = NULL WHERE fcm_token = ?");
            $delU = $db->prepare("DELETE FROM user_fcm_tokens WHERE fcm_token = ?");
            foreach ($deadTokens as $dt) {
                $delPT->execute([$dt]);
                $delP->execute([$dt]);
                $delU->execute([$dt]);
            }
        } catch (Throwable $ignore) {}
    }

    return $sent;
}

/**
 * Store or refresh a partner FCM token (multi-device safe) while keeping legacy column synced.
 */
function hc_upsert_partner_fcm_token(PDO $db, int $partnerId, string $fcmToken, ?string $deviceInfo = null): void {
    $tok = trim($fcmToken);
    if ($partnerId <= 0 || $tok === '') return;
    try {
        $db->prepare("
            INSERT INTO partner_fcm_tokens (partner_id, fcm_token, device_info)
            VALUES (?, ?, ?)
            ON DUPLICATE KEY UPDATE partner_id = VALUES(partner_id), device_info = COALESCE(VALUES(device_info), device_info), updated_at = NOW()
        ")->execute([$partnerId, $tok, $deviceInfo]);
        $db->prepare("UPDATE partner_profiles SET fcm_token = ? WHERE partner_id = ?")
            ->execute([$tok, $partnerId]);
    } catch (Throwable $e) {
        error_log('hc_upsert_partner_fcm_token err: ' . $e->getMessage());
    }
}

/**
 * Push to all active devices registered to a partner_id (multi-device safe via curl_multi).
 */
function hc_push_to_partner(PDO $db, int $partnerId, string $title, string $body, array $data = [], bool $dataOnly = true): bool {
    if ($partnerId <= 0) return false;
    try {
        $tokens = [];
        try {
            $stmt = $db->prepare("SELECT fcm_token FROM partner_fcm_tokens WHERE partner_id = ? AND fcm_token != '' ORDER BY updated_at DESC LIMIT 5");
            $stmt->execute([$partnerId]);
            $tokens = $stmt->fetchAll(PDO::FETCH_COLUMN) ?: [];
        } catch (Throwable $ignore) {}
        if (empty($tokens)) {
            $stmt = $db->prepare("SELECT fcm_token FROM partner_profiles WHERE partner_id = ? LIMIT 1");
            $stmt->execute([$partnerId]);
            $tok = trim((string)($stmt->fetchColumn() ?: ''));
            if ($tok !== '') $tokens[] = $tok;
        }
        if (empty($tokens)) return false;
        if (count($tokens) === 1) {
            return sendFcmNotification((string)$tokens[0], $title, $body, $data, $dataOnly);
        }
        return hc_broadcast_fcm_data($tokens, $title, $body, $data) > 0;
    } catch (Throwable $e) {
        error_log('hc_push_to_partner err: ' . $e->getMessage());
        return false;
    }
}

/**
 * Normalize & validate a rich notification spec for the 9 shared :core RemoteViews templates.
 * Always returns an FCM v1 string=>string data map.
 */
function hc_build_rich_fcm_data(array $spec): array {
    $allowedTemplates = [
        'STANDARD', 'COUNTDOWN_CARD', 'PROMO_HERO', 'ALERT_HIGHLIGHT',
        'INBOX_LIST', 'FLASH_DEAL', 'COUPON_DROP', 'PROGRESS_TRACKER', 'PHOTO_STRIP',
    ];
    $template = strtoupper(trim((string)($spec['template'] ?? 'STANDARD')));
    if (!in_array($template, $allowedTemplates, true)) {
        $template = 'STANDARD';
    }

    $titleHtml = trim((string)($spec['title_html'] ?? $spec['title'] ?? ''));
    $bodyHtml = trim((string)($spec['body_html'] ?? $spec['body'] ?? ''));
    $data = [
        'type' => 'rich_notification',
        'template' => $template,
        'title' => trim(strip_tags($titleHtml)),
        'body' => trim(strip_tags($bodyHtml)),
        'title_html' => $titleHtml,
        'body_html' => $bodyHtml,
        'channel_id' => trim((string)($spec['channel_id'] ?? 'hc_rich_notifications')),
    ];

    $scalarKeys = [
        'notification_id', 'badge_text', 'badge_color', 'accent_color',
        'banner_url', 'deep_link', 'countdown_end_ms', 'countdown_end_sec',
        'countdown_seconds', 'timer_label', 'inbox_summary', 'coupon_code',
        'old_price', 'new_price', 'progress_percent', 'progress_stage',
        'action_1_label', 'action_1_type', 'action_1_value', 'action_1_dismiss',
        'action_2_label', 'action_2_type', 'action_2_value', 'action_2_dismiss',
    ];
    foreach ($scalarKeys as $k) {
        if (isset($spec[$k]) && $spec[$k] !== '' && $spec[$k] !== null) {
            $v = $spec[$k];
            $data[$k] = is_bool($v) ? ($v ? 'true' : 'false') : (string)$v;
        }
    }

    if (!empty($spec['inbox_lines']) && is_array($spec['inbox_lines'])) {
        $data['inbox_lines'] = json_encode(array_values(array_slice(array_map('strval', $spec['inbox_lines']), 0, 7)), JSON_UNESCAPED_UNICODE);
    }
    if (!empty($spec['image_urls']) && is_array($spec['image_urls'])) {
        $data['image_urls'] = json_encode(array_values(array_slice(array_map('strval', $spec['image_urls']), 0, 3)), JSON_UNESCAPED_SLASHES);
    }

    return $data;
}

/**
 * Resolve recipient FCM tokens and broadcast a rich data-only push in parallel chunks.
 */
function hc_send_rich_notification(PDO $db, array $spec, string $audience = 'connect', array $filters = []): array {
    $data = hc_build_rich_fcm_data($spec);
    if ($data['title_html'] === '' && $data['body_html'] === '') {
        return ['sent' => 0, 'targeted' => 0, 'template' => $data['template'], 'error' => 'title or body required'];
    }

    $tokens = [];
    if (!empty($filters['tokens']) && is_array($filters['tokens'])) {
        foreach ($filters['tokens'] as $t) {
            $t = trim((string)$t);
            if ($t !== '') $tokens[] = $t;
        }
    } elseif (!empty($filters['user_ids']) && is_array($filters['user_ids'])) {
        $ids = array_values(array_filter(array_map('intval', $filters['user_ids']), fn($i) => $i > 0));
        if (!empty($ids)) {
            $ph = implode(',', array_fill(0, count($ids), '?'));
            $st = $db->prepare("SELECT fcm_token FROM user_fcm_tokens WHERE user_id IN ($ph) AND fcm_token IS NOT NULL AND fcm_token != ''");
            $st->execute($ids);
            $tokens = array_merge($tokens, $st->fetchAll(PDO::FETCH_COLUMN) ?: []);
        }
    } elseif (!empty($filters['partner_ids']) && is_array($filters['partner_ids'])) {
        $ids = array_values(array_filter(array_map('intval', $filters['partner_ids']), fn($i) => $i > 0));
        if (!empty($ids)) {
            $ph = implode(',', array_fill(0, count($ids), '?'));
            $st = $db->prepare("SELECT fcm_token FROM partner_profiles WHERE partner_id IN ($ph) AND fcm_token IS NOT NULL AND fcm_token != ''");
            $st->execute($ids);
            $tokens = array_merge($tokens, $st->fetchAll(PDO::FETCH_COLUMN) ?: []);
        }
    } else {
        $aud = strtolower(trim($audience));
        if ($aud === 'connect' || $aud === 'all') {
            $st = $db->query("SELECT DISTINCT fcm_token FROM user_fcm_tokens WHERE fcm_token IS NOT NULL AND fcm_token != ''");
            $tokens = array_merge($tokens, $st->fetchAll(PDO::FETCH_COLUMN) ?: []);
        }
        if ($aud === 'partner' || $aud === 'all') {
            $roleFilter = trim((string)($filters['partner_role'] ?? ''));
            if ($roleFilter !== '') {
                $st = $db->prepare("SELECT DISTINCT fcm_token FROM partner_profiles WHERE role = ? AND fcm_token IS NOT NULL AND fcm_token != ''");
                $st->execute([$roleFilter]);
            } else {
                $st = $db->query("SELECT DISTINCT fcm_token FROM partner_profiles WHERE fcm_token IS NOT NULL AND fcm_token != ''");
            }
            $tokens = array_merge($tokens, $st->fetchAll(PDO::FETCH_COLUMN) ?: []);
        }
    }

    $uniqueTokens = array_values(array_unique(array_filter(array_map('trim', $tokens))));
    $sent = 0;
    foreach (array_chunk($uniqueTokens, 200) as $chunk) {
        $sent += hc_broadcast_fcm_data(
            $chunk,
            (string)($data['title'] ?? ''),
            (string)($data['body'] ?? ''),
            $data
        );
    }

    return [
        'template' => $data['template'],
        'audience' => $audience,
        'targeted' => count($uniqueTokens),
        'sent' => $sent,
        'dry_run' => false,
    ];
}
