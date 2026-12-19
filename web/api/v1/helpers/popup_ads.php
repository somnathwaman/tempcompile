<?php
/**
 * Popup Ads API helper for Hingoli Connect & Hingoli Connect Partner
 *
 * Routes:
 *   GET  /popup-ads?app=connect|partner
 *   POST /popup-ads/{ad_id}/event   { event_type: impression|click|dismiss, app: connect|partner, screen_key, user_id }
 */

function handlePopupAds($method, $segments) {
    $db = getDB();

    // GET /popup-ads?app=connect|partner
    if ($method === 'GET' && empty($segments)) {
        $app = strtolower(trim($_GET['app'] ?? 'connect'));
        if (!in_array($app, ['connect', 'partner'], true)) {
            $app = 'connect';
        }

        try {
            $stmt = $db->prepare("
                SELECT
                    ad_id, title, target_app, media_type,
                    portrait_url, landscape_url,
                    cta_text, cta_color, deeplink_url,
                    trigger_type, target_screens, show_frequency,
                    max_impressions_per_user, auto_dismiss_seconds,
                    dismiss_on_video_end, mute_video_by_default,
                    delay_seconds, priority
                FROM popup_ads
                WHERE is_active = 1
                  AND target_app IN ('both', ?)
                  AND (starts_at IS NULL OR starts_at <= NOW())
                  AND (ends_at IS NULL OR ends_at >= NOW())
                  AND (COALESCE(portrait_url, '') <> '' OR COALESCE(landscape_url, '') <> '')
                ORDER BY priority DESC, ad_id DESC
                LIMIT 20
            ");
            $stmt->execute([$app]);
            $rows = $stmt->fetchAll(PDO::FETCH_ASSOC);

            $ads = array_map(function ($r) {
                return [
                    'ad_id' => (int)$r['ad_id'],
                    'title' => (string)$r['title'],
                    'target_app' => (string)$r['target_app'],
                    'media_type' => (string)$r['media_type'],
                    'portrait_url' => $r['portrait_url'] ?: null,
                    'landscape_url' => $r['landscape_url'] ?: null,
                    'cta_text' => (string)($r['cta_text'] ?: 'पहा'),
                    'cta_color' => (string)($r['cta_color'] ?: '#116DB6'),
                    'deeplink_url' => (string)($r['deeplink_url'] ?: 'https://hingoliconnect.in/home'),
                    'trigger_type' => (string)$r['trigger_type'],
                    'target_screens' => (string)($r['target_screens'] ?: '*'),
                    'show_frequency' => (string)$r['show_frequency'],
                    'max_impressions_per_user' => (int)$r['max_impressions_per_user'],
                    'auto_dismiss_seconds' => (int)$r['auto_dismiss_seconds'],
                    'dismiss_on_video_end' => ((int)$r['dismiss_on_video_end']) === 1,
                    'mute_video_by_default' => ((int)$r['mute_video_by_default']) === 1,
                    'delay_seconds' => (int)$r['delay_seconds'],
                    'priority' => (int)$r['priority'],
                ];
            }, $rows);

            successResponse($ads);
        } catch (Throwable $e) {
            error_log('Popup ads fetch failed: ' . $e->getMessage());
            successResponse([]);
        }
        return;
    }

    // POST /popup-ads/{ad_id}/event
    if ($method === 'POST' && count($segments) >= 2 && is_numeric($segments[0]) && $segments[1] === 'event') {
        $adId = (int)$segments[0];
        $input = json_decode(file_get_contents('php://input'), true) ?: [];
        $eventType = strtolower(trim($input['event_type'] ?? ''));
        $app = strtolower(trim($input['app'] ?? 'connect'));
        $screenKey = substr(trim((string)($input['screen_key'] ?? '')), 0, 64);
        $userId = isset($input['user_id']) && (int)$input['user_id'] > 0 ? (int)$input['user_id'] : null;

        if (!in_array($eventType, ['impression', 'click', 'dismiss'], true)) {
            errorResponse('Invalid event_type', 400);
            return;
        }
        if (!in_array($app, ['connect', 'partner'], true)) {
            $app = 'connect';
        }

        try {
            $col = $eventType === 'click'
                ? 'click_count'
                : ($eventType === 'dismiss' ? 'dismiss_count' : 'impression_count');

            $db->prepare("UPDATE popup_ads SET {$col} = {$col} + 1 WHERE ad_id = ?")->execute([$adId]);
            $db->prepare("
                INSERT INTO popup_ad_events (ad_id, app_name, user_id, event_type, screen_key)
                VALUES (?, ?, ?, ?, ?)
            ")->execute([$adId, $app, $userId, $eventType, $screenKey ?: null]);

            successResponse(['recorded' => true]);
        } catch (Throwable $e) {
            error_log('Popup ad event failed: ' . $e->getMessage());
            successResponse(['recorded' => false]);
        }
        return;
    }

    errorResponse('Popup ad route not found', 404);
}
