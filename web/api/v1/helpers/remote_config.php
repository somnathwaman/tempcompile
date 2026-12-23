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

    $defaultHelplines = [
        'police' => ['label_en' => 'Police 100', 'label_mr' => 'पोलीस 100', 'phone' => '100'],
        'ambulance' => ['label_en' => 'Ambulance 108', 'label_mr' => 'अँब्युलन्स 108', 'phone' => '108'],
        'blood_bank' => ['label_en' => 'Blood Bank 104', 'label_mr' => 'रक्तपेढी 104', 'phone' => '104'],
        'civil_hospital' => ['label_en' => 'Civil Hospital Hingoli', 'label_mr' => 'सिव्हिल हॉस्पिटल हिंगोली', 'phone' => '02456221008'],
        'default_dial' => ['label_en' => 'Hingoli Directory Desk', 'label_mr' => 'हिंगोली मदत केंद्र', 'phone' => '02456221144'],
    ];

    $defaultRideSettings = [
        'center_lat' => 19.7157,
        'center_lng' => 77.1494,
        'service_radius_km' => 11.5,
        'max_rider_zoom_radius_km' => 5.0,
        'default_zoom' => 15.5,
        'focus_zoom' => 16.5,
        'map_bike_height_dp' => 38,
        'map_auto_height_dp' => 36,
        'map_cab_height_dp' => 42,
        'bike_eta_offset_mins' => -1,
        'auto_eta_offset_mins' => 0,
        'cab_eta_offset_mins' => 2,
        'bike_fixed_pax' => 1,
        'auto_fixed_pax' => 3,
        'cab_fixed_pax' => 4,
        'bike_cta_bg_hex' => '#FACC15',
        'bike_cta_text_hex' => '#0F172A',
        'default_cta_bg_hex' => '#116DB6',
        'fallback_fares' => [
            'bike' => ['base' => 15.0, 'base_km' => 2.0, 'per_km' => 6.0, 'round_to' => 5],
            'auto' => ['base' => 20.0, 'base_km' => 3.0, 'per_km' => 10.0, 'round_to' => 1],
            'cab' => ['base' => 99.0, 'base_km' => 2.0, 'per_km' => 22.0, 'round_to' => 5],
            'parcel' => ['base' => 45.0, 'base_km' => 1.5, 'per_km' => 18.0, 'round_to' => 5],
        ],
    ];

    $defaultFeatures = [
        'rides' => true,
        'bazaar' => true,
        'print_xerox' => true,
        'real_estate' => true,
        'sell_old' => true,
        'hingoli_live' => true,
        'reels' => true,
        'b2b' => true,
        'voice_call' => true,
        'chat' => true,
    ];

    $defaultPrintSettings = [
        'max_upload_mb' => 50,
    ];

    $defaultAppSettings = [
        'upload_max_width' => 1920,
        'upload_max_height' => 1080,
        'upload_quality' => 80,
        'banner_cache_hours' => 24,
        'memory_cache_mins' => 30,
        'silent_refresh_mins' => 2,
    ];

    $defaultRapidoSettings = [
        'glide_duration_ms' => 1600,
        'free_wait_seconds' => 180,
        'retry_tip_options_inr' => [10, 20, 30],
        'sos_phone_key' => 'police',
        'share_base_url' => 'https://hingoliconnect.in/api/v1/rides/track/',
        'customer_cancel_reasons' => [
            ['en' => 'Captain is taking too long', 'mr' => 'ड्रायव्हरला खूप उशीर होत आहे'],
            ['en' => 'Changed my mind / plan', 'mr' => 'माझा प्लॅन बदलला'],
            ['en' => 'Wrong pickup location', 'mr' => 'चुकीचे पिकअप ठिकाण'],
            ['en' => 'Booked another ride', 'mr' => 'दुसरी गाडी बुक केली'],
        ],
        'rating_tags' => [
            ['key' => 'fast', 'en' => 'Fast Pickup', 'mr' => 'वेळेवर पिकअप'],
            ['key' => 'polite', 'en' => 'Polite', 'mr' => 'नम्र वागणूक'],
            ['key' => 'safe', 'en' => 'Safe Driving', 'mr' => 'सुरक्षित प्रवास'],
            ['key' => 'clean', 'en' => 'Clean Vehicle', 'mr' => 'स्वच्छ वाहन'],
        ],
        'quick_reply_chips' => [
            ['en' => "I'm at the pickup spot", 'mr' => 'मी पिकअप ठिकाणी आहे'],
            ['en' => 'Coming in 2 minutes', 'mr' => '२ मिनिटांत येतोय'],
            ['en' => 'Please call me', 'mr' => 'कृपया मला कॉल करा'],
        ],
        'driver_quick_reply_chips' => [
            ['en' => 'I am outside', 'mr' => 'मी बाहेर थांबलो आहे'],
            ['en' => 'Waiting at pickup gate', 'mr' => 'मी गेटजवळ वाट पाहत आहे'],
            ['en' => 'Reaching in 2 minutes', 'mr' => '२ मिनिटांत पोहोचतोय'],
        ],
        'daily_target_rides' => 5,
        'daily_target_bonus_inr' => 50,
        'wave_first_count' => 3,
        'wave_delay_seconds' => 15,
        'allow_scheduled_rides' => true,
        'allow_coupons' => true,
    ];

    $defaultBazaarIcons = [
        'grocery' => 'https://hingoliconnect.in/uploads/r2_webp/assets/bazaar/img_bz_cat_grocery.webp',
        'mobile' => 'https://hingoliconnect.in/uploads/r2_webp/assets/bazaar/img_bz_cat_mobile.webp',
        'electronics' => 'https://hingoliconnect.in/uploads/r2_webp/assets/bazaar/img_bz_cat_electronics.webp',
        'fashion' => 'https://hingoliconnect.in/uploads/r2_webp/assets/bazaar/img_bz_cat_fashion.webp',
        'furniture' => 'https://hingoliconnect.in/uploads/r2_webp/assets/bazaar/img_bz_cat_furniture.webp',
        'medicine' => 'https://hingoliconnect.in/uploads/r2_webp/assets/bazaar/img_bz_cat_medicine.webp',
        'beauty' => 'https://hingoliconnect.in/uploads/r2_webp/assets/bazaar/img_bz_cat_beauty.webp',
        'sports' => 'https://hingoliconnect.in/uploads/r2_webp/assets/bazaar/img_bz_cat_sports.webp',
    ];

    $defaultRateIcons = [
        'halad' => 'https://hingoliconnect.in/uploads/r2_webp/assets/rates/rate_halad.webp',
        'soyabean' => 'https://hingoliconnect.in/uploads/r2_webp/assets/rates/rate_soyabean.webp',
        'kapus' => 'https://hingoliconnect.in/uploads/r2_webp/assets/rates/rate_kapus.webp',
        'chana' => 'https://hingoliconnect.in/uploads/r2_webp/assets/rates/rate_chana.webp',
        'toor' => 'https://hingoliconnect.in/uploads/r2_webp/assets/rates/rate_toor.webp',
        'gold_24k' => 'https://hingoliconnect.in/uploads/r2_webp/assets/rates/rate_gold_24k.webp',
        'gold_22k' => 'https://hingoliconnect.in/uploads/r2_webp/assets/rates/rate_gold_22k.webp',
        'silver_1kg' => 'https://hingoliconnect.in/uploads/r2_webp/assets/rates/rate_silver_1kg.webp',
    ];

    $defaultPartnerAuthBanners = [
        [
            'id' => 1,
            'title_mr' => 'शून्य कमिशन — थेट कमाई सुरू करा!',
            'title_en' => 'Zero Commission — Start Earning Today!',
            'image_url' => 'https://hingoliconnect.in/uploads/r2_webp/assets/home/img_home_banner_hingoli.webp',
            'link_url' => '',
        ],
        [
            'id' => 2,
            'title_mr' => 'बाईक, ऑटो आणि कॅब कॅप्टनसाठी मोठी संधी',
            'title_en' => 'Big Opportunity for Bike, Auto & Cab Captains',
            'image_url' => 'https://hingoliconnect.in/uploads/r2_webp/assets/travel/travel_agency_banner.webp',
            'link_url' => '',
        ],
    ];

    $toBool = static function ($raw, bool $default = false): bool {
        if ($raw === null || $raw === '') return $default;
        return in_array(strtolower(trim((string)$raw)), ['1', 'true', 'yes', 'on'], true);
    };

    successResponse([
        'maintenance' => [
            'enabled' => $toBool($cfg['maintenance_mode'] ?? 'false', false),
            'message_en' => (string)($cfg['maintenance_message_en'] ?? 'Hingoli Connect is undergoing quick maintenance. Please try again shortly.'),
            'message_mr' => (string)($cfg['maintenance_message_mr'] ?? 'हिंगोली कनेक्टमध्ये सध्या तांत्रिक काम सुरू आहे. कृपया थोड्या वेळाने पुन्हा प्रयत्न करा.'),
        ],
        'app_versions' => [
            'consumer' => [
                'latest_version' => (string)($cfg['latest_version'] ?? '1.0.14'),
                'min_version' => (string)($cfg['min_version'] ?? '1.0.8'),
                'force_update' => $toBool($cfg['force_update'] ?? '0', false),
                'message_en' => (string)($cfg['update_message'] ?? 'A new version of Hingoli Connect is available. Please update to continue.'),
                'message_mr' => (string)($cfg['update_message_mr'] ?? 'हिंगोली कनेक्टचे नवीन अपडेट उपलब्ध आहे. कृपया अ‍ॅप अपडेट करा.'),
                'play_store_url' => (string)($cfg['play_store_url'] ?? 'https://play.google.com/store/apps/details?id=com.hingoli.hub'),
            ],
            'partner' => [
                'latest_version' => (string)($cfg['partner_latest_version'] ?? '2.0.5'),
                'min_version' => (string)($cfg['partner_min_version'] ?? '2.0.0'),
                'force_update' => $toBool($cfg['partner_force_update'] ?? '0', false),
                'message_en' => (string)($cfg['partner_update_message_en'] ?? 'A new version of Hingoli Connect Partner is available. Please update to continue.'),
                'message_mr' => (string)($cfg['partner_update_message_mr'] ?? 'हिंगोली कनेक्ट पार्टनरचे नवीन अपडेट उपलब्ध आहे. कृपया अ‍ॅप अपडेट करा.'),
                'play_store_url' => (string)($cfg['partner_play_store_url'] ?? 'https://play.google.com/store/apps/details?id=com.hellohingoli.info'),
            ],
        ],
        'features' => hc_decode_json_array((string)($cfg['features_json'] ?? ''), $defaultFeatures),
        'helplines' => hc_decode_json_array((string)($cfg['helplines_json'] ?? ''), $defaultHelplines),
        'ride_settings' => hc_decode_json_array((string)($cfg['ride_settings_json'] ?? ''), $defaultRideSettings),
        'print_settings' => hc_decode_json_array((string)($cfg['print_settings_json'] ?? ''), $defaultPrintSettings),
        'app_settings' => hc_decode_json_array((string)($cfg['app_settings_json'] ?? ''), $defaultAppSettings),
        'rapido_settings' => hc_decode_json_array((string)($cfg['rapido_settings_json'] ?? ''), $defaultRapidoSettings),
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
            'home_banner_hingoli_url' => (string)($cfg['home_banner_hingoli_url'] ?? 'https://hingoliconnect.in/uploads/r2_webp/assets/home/img_home_banner_hingoli.webp'),
            'home_hero_auto_url' => (string)($cfg['home_hero_auto_url'] ?? 'https://hingoliconnect.in/uploads/r2_webp/assets/home/img_home_hero_auto.webp'),
            'home_hero_bazaar_url' => (string)($cfg['home_hero_bazaar_url'] ?? 'https://hingoliconnect.in/uploads/r2_webp/assets/home/img_home_hero_bazaar.webp'),
            'partner_app_logo_url' => (string)($cfg['partner_app_logo_url'] ?? 'https://hingoliconnect.in/uploads/r2_webp/assets/home/img_partner_app_logo.webp'),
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
            'bazaar_category_icons' => hc_decode_json_array((string)($cfg['bazaar_category_icons_json'] ?? ''), $defaultBazaarIcons),
            'live_rate_icons' => hc_decode_json_array((string)($cfg['live_rate_icons_json'] ?? ''), $defaultRateIcons),
        ],
        'social_links' => hc_decode_json_array((string)($cfg['social_links_json'] ?? ''), $defaultSocial),
        'partner_auth_banners' => hc_decode_json_array((string)($cfg['partner_auth_banners_json'] ?? ''), $defaultPartnerAuthBanners),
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
