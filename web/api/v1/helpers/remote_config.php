<?php
/**
 * Remote Bootstrap Config, Map Landmarks, Transport Catalog & WebRTC ICE Servers
 * Serves a single tiny gzipped payload so both Connect & Partner apps stay
 * backend-driven with minimal API calls and graceful offline fallbacks.
 */

function hc_load_app_config_map(PDO $db): array {
    $cacheKey = 'hc_app_config_map_v1';
    if (function_exists('apcu_fetch')) {
        $ok = false;
        $cached = apcu_fetch($cacheKey, $ok);
        if ($ok && is_array($cached)) return $cached;
    }
    $rows = $db->query("SELECT config_key, config_value FROM app_config")->fetchAll(PDO::FETCH_KEY_PAIR);
    $map = is_array($rows) ? $rows : [];
    if (function_exists('apcu_store') && !empty($map)) {
        apcu_store($cacheKey, $map, 60);
    }
    return $map;
}

function hc_decode_json_array(string $raw, array $fallback): array {
    $decoded = json_decode($raw, true);
    return is_array($decoded) ? $decoded : $fallback;
}

/**
 * Single backend source of truth for whether live ride services (bike/auto/cab) are open.
 * Checks BOTH instant manual kill-switch (`rides_enabled`) AND optional daily IST schedule
 * (`rides_auto_schedule_enabled`, `rides_open_time_ist`, `rides_close_time_ist`).
 */
function hc_get_rides_service_status(PDO $db): array {
    $cfg = hc_load_app_config_map($db);
    $manualRaw = strtolower(trim((string)($cfg['rides_enabled'] ?? 'true')));
    $manualEnabled = !in_array($manualRaw, ['0', 'false', 'no', 'off'], true);

    $schedRaw = strtolower(trim((string)($cfg['rides_auto_schedule_enabled'] ?? 'false')));
    $scheduleEnabled = in_array($schedRaw, ['1', 'true', 'yes', 'on'], true);

    $openTime = trim((string)($cfg['rides_open_time_ist'] ?? '06:00'));
    $closeTime = trim((string)($cfg['rides_close_time_ist'] ?? '23:00'));
    if (!preg_match('/^([01]?\d|2[0-3]):([0-5]\d)$/', $openTime, $om)) {
        $openTime = '06:00';
        $om = [0, '06', '00'];
    }
    if (!preg_match('/^([01]?\d|2[0-3]):([0-5]\d)$/', $closeTime, $cm)) {
        $closeTime = '23:00';
        $cm = [0, '23', '00'];
    }

    $ist = new DateTimeZone('Asia/Kolkata');
    $nowIst = new DateTimeImmutable('now', $ist);
    $nowMins = ((int)$nowIst->format('H')) * 60 + (int)$nowIst->format('i');
    $openMins = ((int)$om[1]) * 60 + (int)$om[2];
    $closeMins = ((int)$cm[1]) * 60 + (int)$cm[2];

    if ($openMins === $closeMins) {
        $withinHours = true;
    } elseif ($openMins < $closeMins) {
        $withinHours = ($nowMins >= $openMins && $nowMins < $closeMins);
    } else {
        // Overnight window (e.g., 22:00 -> 05:00)
        $withinHours = ($nowMins >= $openMins || $nowMins < $closeMins);
    }

    $closedReason = null;
    if (!$manualEnabled) {
        $closedReason = 'manual_switch';
    } elseif ($scheduleEnabled && !$withinHours) {
        $closedReason = 'outside_hours';
    }

    $msgMr = trim((string)($cfg['rides_closed_message_mr'] ?? 'सध्या राईड सेवा बंद आहे. सेवा वेळ: सकाळी ६:०० ते रात्री ११:०० वाजेपर्यंत.'));
    $msgEn = trim((string)($cfg['rides_closed_message_en'] ?? 'Ride service is currently closed. Operating hours: 6:00 AM – 11:00 PM IST.'));

    return [
        'enabled' => $closedReason === null,
        'manual_enabled' => $manualEnabled,
        'schedule_enabled' => $scheduleEnabled,
        'open_time_ist' => $openTime,
        'close_time_ist' => $closeTime,
        'current_time_ist' => $nowIst->format('H:i'),
        'closed_reason' => $closedReason,
        'message_mr' => $msgMr,
        'message_en' => $msgEn,
    ];
}

/**
 * Global call-mode override (`app_config.global_call_mode`):
 * - 'auto'   : respect each individual user/partner `call_mode` column (default)
 * - 'direct' : force DIRECT SIM phone calls for ALL customers, drivers, and businesses
 * - 'inapp'  : force IN-APP WebRTC calls for ALL customers, drivers, and businesses
 */
function hc_get_global_call_mode(PDO $db): string {
    $cfg = hc_load_app_config_map($db);
    $mode = strtolower(trim((string)($cfg['global_call_mode'] ?? 'auto')));
    return in_array($mode, ['direct', 'inapp', 'auto'], true) ? $mode : 'auto';
}

function hc_apply_global_call_mode(PDO $db, string $individualMode): string {
    $global = hc_get_global_call_mode($db);
    if ($global === 'direct' || $global === 'inapp') {
        return $global;
    }
    return $individualMode === 'inapp' ? 'inapp' : 'direct';
}

function hc_get_landmarks(PDO $db, bool $activeOnly = true): array {
    $cacheKey = 'hc_landmarks_v1_' . ($activeOnly ? '1' : '0');
    if (function_exists('apcu_fetch')) {
        $ok = false;
        $cached = apcu_fetch($cacheKey, $ok);
        if ($ok && is_array($cached)) return $cached;
    }
    $sql = "SELECT id, name_en, name_mr, landmark_type, latitude, longitude, is_popular, sort_order, is_active
            FROM map_landmarks"
        . ($activeOnly ? " WHERE is_active = 1" : "")
        . " ORDER BY sort_order, id";
    $rows = $db->query($sql)->fetchAll(PDO::FETCH_ASSOC);
    $items = [];
    $seen = [];
    foreach ($rows as $r) {
        $nameEn = trim((string)$r['name_en']);
        $seen[mb_strtolower($nameEn)] = true;
        $items[] = [
            'id' => (int)$r['id'],
            'name_en' => $nameEn,
            'name_mr' => (string)$r['name_mr'],
            'landmark_type' => (string)$r['landmark_type'],
            'latitude' => (float)$r['latitude'],
            'longitude' => (float)$r['longitude'],
            'is_popular' => (bool)$r['is_popular'],
            'sort_order' => (int)$r['sort_order'],
            'is_active' => (bool)$r['is_active'],
        ];
    }

    // Merge real active geocoded businesses/shops/services (excluding generic city centroid placeholders)
    if ($activeOnly) {
        $lRows = $db->query("
            SELECT listing_id, title, location, latitude, longitude
            FROM listings
            WHERE status = 'active'
              AND latitude IS NOT NULL AND longitude IS NOT NULL
              AND latitude BETWEEN 19.65 AND 19.79
              AND longitude BETWEEN 77.08 AND 77.22
              AND NOT (ABS(latitude - 19.7157) < 0.0001 AND ABS(longitude - 77.1494) < 0.0001)
              AND NOT (ABS(latitude - 19.7173) < 0.0001 AND ABS(longitude - 77.1489) < 0.0001)
            ORDER BY is_featured DESC, listing_id ASC
            LIMIT 250
        ")->fetchAll(PDO::FETCH_ASSOC);
        foreach ($lRows as $lr) {
            $title = trim((string)($lr['title'] ?? ''));
            if ($title === '') continue;
            $key = mb_strtolower($title);
            if (isset($seen[$key])) continue;
            $seen[$key] = true;
            $locShort = trim(explode(',', (string)($lr['location'] ?? 'हिंगोली'))[0]);
            $labelMr = $locShort !== '' && strcasecmp($locShort, 'Hingoli') !== 0
                ? "$title • $locShort"
                : "$title, हिंगोली";
            $items[] = [
                'id' => 100000 + (int)$lr['listing_id'],
                'name_en' => $title . ($locShort !== '' ? ", $locShort" : ''),
                'name_mr' => $labelMr,
                'landmark_type' => 'business',
                'latitude' => (float)$lr['latitude'],
                'longitude' => (float)$lr['longitude'],
                'is_popular' => false,
                'sort_order' => 500,
                'is_active' => true,
            ];
        }
    }
    if (function_exists('apcu_store') && !empty($items)) {
        apcu_store($cacheKey, $items, 60);
    }
    return $items;
}

function hc_get_transport_catalog(PDO $db, ?string $catalogType = null, bool $activeOnly = true): array {
    $conds = [];
    $params = [];
    if ($activeOnly) {
        $conds[] = "is_active = 1";
    }
    if ($catalogType !== null && in_array($catalogType, ['tempo', 'travel'], true)) {
        $conds[] = "catalog_type = ?";
        $params[] = $catalogType;
    }
    $sql = "SELECT id, code, catalog_type, name_mr, name_en, subtitle_mr, subtitle_en,
                   flat_price_label, ac_rate_per_km, non_ac_rate_per_km, min_km,
                   image_url, sort_order, is_active
            FROM transport_catalog"
        . (!empty($conds) ? " WHERE " . implode(' AND ', $conds) : "")
        . " ORDER BY sort_order, id";
    $stmt = $db->prepare($sql);
    $stmt->execute($params);
    return array_map(fn($r) => [
        'id' => (int)$r['id'],
        'code' => (string)$r['code'],
        'catalog_type' => (string)$r['catalog_type'],
        'name_mr' => (string)$r['name_mr'],
        'name_en' => (string)$r['name_en'],
        'subtitle_mr' => (string)($r['subtitle_mr'] ?? ''),
        'subtitle_en' => (string)($r['subtitle_en'] ?? ''),
        'flat_price_label' => (string)($r['flat_price_label'] ?? ''),
        'ac_rate_per_km' => $r['ac_rate_per_km'] !== null ? (float)$r['ac_rate_per_km'] : null,
        'non_ac_rate_per_km' => $r['non_ac_rate_per_km'] !== null ? (float)$r['non_ac_rate_per_km'] : null,
        'min_km' => $r['min_km'] !== null ? (int)$r['min_km'] : null,
        'image_url' => $r['image_url'],
        'sort_order' => (int)$r['sort_order'],
        'is_active' => (bool)$r['is_active'],
    ], $stmt->fetchAll(PDO::FETCH_ASSOC));
}

function handleRemoteConfigBootstrap(string $method): void {
    if ($method !== 'GET') {
        errorResponse('Method not allowed', 405);
    }

    $db = getDB();
    $cfg = hc_load_app_config_map($db);

    $defaultIce = [
        ['urls' => 'stun:stun.l.google.com:19302'],
        ['urls' => 'stun:stun1.l.google.com:19302'],
        ['urls' => 'stun:stun.cloudflare.com:3478'],
        ['urls' => 'turn:openrelay.metered.ca:80', 'username' => 'openrelayproject', 'credential' => 'openrelayproject'],
        ['urls' => 'turn:openrelay.metered.ca:443', 'username' => 'openrelayproject', 'credential' => 'openrelayproject'],
        ['urls' => 'turn:openrelay.metered.ca:443?transport=tcp', 'username' => 'openrelayproject', 'credential' => 'openrelayproject'],
    ];

    $defaultSocial = [
        ['key' => 'instagram', 'title' => 'Instagram', 'url' => 'https://www.instagram.com/hingolihub', 'icon_url' => 'https://hingoliconnect.in/uploads/r2_webp/assets/social/instagram.webp'],
        ['key' => 'facebook', 'title' => 'Facebook', 'url' => 'https://www.facebook.com/hingolihub', 'icon_url' => 'https://hingoliconnect.in/uploads/r2_webp/assets/social/facebook.webp'],
        ['key' => 'playstore', 'title' => 'Play Store', 'url' => 'https://play.google.com/store/apps/details?id=com.hingoli.hub', 'icon_url' => 'https://hingoliconnect.in/uploads/r2_webp/assets/social/playstore.webp'],
        ['key' => 'whatsapp', 'title' => 'WhatsApp', 'url' => 'https://wa.me/912456796460?text=Hingoli%20Connect', 'icon_url' => 'https://hingoliconnect.in/uploads/r2_webp/assets/social/whatsapp.webp'],
    ];

    $defaultCancelReasons = [
        ['en' => 'Customer not responding', 'mr' => 'ग्राहक प्रतिसाद देत नाही'],
        ['en' => 'Customer asked to cancel', 'mr' => 'ग्राहकाने रद्द करण्यास सांगितले'],
        ['en' => 'Wrong pickup location', 'mr' => 'चुकीचे पिकअप ठिकाण'],
        ['en' => 'Vehicle / personal issue', 'mr' => 'वाहन किंवा वैयक्तिक अडचण'],
    ];

    $deliveryCfg = function_exists('hc_get_bazaar_delivery_config')
        ? hc_get_bazaar_delivery_config()
        : null;

    successResponse([
        'support' => [
            'phone' => (string)($cfg['support_phone'] ?? '02456796460'),
            'whatsapp' => (string)($cfg['support_whatsapp'] ?? '+912456796460'),
            'email' => (string)($cfg['support_email'] ?? 'support@hingoliconnect.in'),
            'partner_play_store_url' => (string)($cfg['partner_play_store_url'] ?? 'https://play.google.com/store/apps/details?id=com.hellohingoli.info'),
            'play_store_url' => (string)($cfg['play_store_url'] ?? 'https://play.google.com/store/apps/details?id=com.hingoli.hub'),
            'chat_partner_id' => (int)($cfg['support_chat_partner_id'] ?? 0),
            'chat_name' => (string)($cfg['support_chat_name'] ?? 'Hingoli Connect Support'),
            'chat_phone' => (string)($cfg['support_chat_phone'] ?? ''),
            'chat_user_id' => (int)($cfg['support_chat_user_id'] ?? 0),
        ],
        'monetization' => [
            'plan_monthly_inr' => (int)($cfg['plan_monthly_inr'] ?? 199),
            'bid_step_inr' => (int)($cfg['bid_step_inr'] ?? 99),
            'old_listing_fee_inr' => (int)($cfg['old_listing_fee_inr'] ?? 0),
            'captain_daily_pass_enabled' => strtolower((string)($cfg['captain_daily_pass_enabled'] ?? 'false')) === 'true',
            'captain_daily_pass_amount_inr' => (int)($cfg['captain_daily_pass_amount_inr'] ?? 20),
            'rider_reward_per_ride_inr' => (int)($cfg['rider_reward_per_ride_inr'] ?? 5),
            'wallet_min_withdrawal_inr' => (int)($cfg['wallet_min_withdrawal_inr'] ?? 100),
        ],
        'assets' => [
            'fallback_bazaar_hero_url' => (string)($cfg['fallback_bazaar_hero_url'] ?? 'https://hingoliconnect.in/uploads/r2_webp/assets/home/hero_bazaar.webp'),
            'bazaar_festival_banner_url' => (string)($cfg['bazaar_festival_banner_url'] ?? 'https://hingoliconnect.in/uploads/r2_webp/assets/bazaar/img_bazaar_festival_banner.webp'),
            'bike_icon_url' => (string)($cfg['bike_icon_url'] ?? 'https://hingoliconnect.in/uploads/r2_webp/assets/travel/hc_bike.webp?v=2'),
            'auto_icon_url' => (string)($cfg['auto_icon_url'] ?? 'https://hingoliconnect.in/uploads/r2_webp/assets/travel/hc_auto.webp'),
            'cab_icon_url' => (string)($cfg['cab_icon_url'] ?? 'https://hingoliconnect.in/uploads/r2_webp/assets/travel/hc_cab.webp'),
            'parcel_icon_url' => (string)($cfg['parcel_icon_url'] ?? 'https://hingoliconnect.in/uploads/r2_webp/assets/travel/hc_parcel.webp'),
            'map_bike_icon_url' => (string)($cfg['map_bike_icon_url'] ?? 'https://hingoliconnect.in/uploads/r2_webp/assets/travel/map_bike.webp'),
            'map_auto_icon_url' => (string)($cfg['map_auto_icon_url'] ?? 'https://hingoliconnect.in/uploads/r2_webp/assets/travel/map_auto.webp'),
            'map_cab_icon_url' => (string)($cfg['map_cab_icon_url'] ?? 'https://hingoliconnect.in/uploads/r2_webp/assets/travel/map_cab.webp'),
            'partner_delivery_icon_url' => (string)($cfg['partner_delivery_icon_url'] ?? 'https://hingoliconnect.in/uploads/r2_webp/assets/partner/delivery_boy.webp'),
            'partner_service_icon_url' => (string)($cfg['partner_service_icon_url'] ?? 'https://hingoliconnect.in/uploads/r2_webp/assets/partner/electrician.webp'),
            'partner_shop_icon_url' => (string)($cfg['partner_shop_icon_url'] ?? 'https://hingoliconnect.in/uploads/r2_webp/assets/partner/shop.webp'),
        ],
        'social_links' => hc_decode_json_array((string)($cfg['social_links_json'] ?? ''), $defaultSocial),
        'webrtc_ice_servers' => hc_decode_json_array((string)($cfg['webrtc_ice_servers_json'] ?? ''), $defaultIce),
        'ride_cancel_reasons' => hc_decode_json_array((string)($cfg['ride_cancel_reasons_json'] ?? ''), $defaultCancelReasons),
        'rides_service' => hc_get_rides_service_status($db),
        'global_call_mode' => hc_get_global_call_mode($db),
        'bazaar_delivery' => $deliveryCfg,
        'landmarks' => hc_get_landmarks($db, true),
        'transport_catalog' => hc_get_transport_catalog($db, null, true),
    ]);
}

function handleLandmarksEndpoint(string $method): void {
    if ($method !== 'GET') errorResponse('Method not allowed', 405);
    successResponse(hc_get_landmarks(getDB(), true));
}

function handleTransportCatalogEndpoint(string $method): void {
    if ($method !== 'GET') errorResponse('Method not allowed', 405);
    $type = getQueryParam('type');
    successResponse(hc_get_transport_catalog(getDB(), $type ? (string)$type : null, true));
}

function handleIceServersEndpoint(string $method): void {
    if ($method !== 'GET') errorResponse('Method not allowed', 405);
    $cfg = hc_load_app_config_map(getDB());
    $fallback = [
        ['urls' => 'stun:stun.l.google.com:19302'],
        ['urls' => 'stun:stun1.l.google.com:19302'],
        ['urls' => 'stun:stun.cloudflare.com:3478'],
        ['urls' => 'turn:openrelay.metered.ca:80', 'username' => 'openrelayproject', 'credential' => 'openrelayproject'],
        ['urls' => 'turn:openrelay.metered.ca:443', 'username' => 'openrelayproject', 'credential' => 'openrelayproject'],
        ['urls' => 'turn:openrelay.metered.ca:443?transport=tcp', 'username' => 'openrelayproject', 'credential' => 'openrelayproject'],
    ];
    successResponse(hc_decode_json_array((string)($cfg['webrtc_ice_servers_json'] ?? ''), $fallback));
}
