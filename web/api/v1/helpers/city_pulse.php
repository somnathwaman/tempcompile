<?php
declare(strict_types=1);

/**
 * Hingoli Connect — Live City Pulse API (Mandi Rates, Gold/Silver, Weather, Bus/Train, Bharti & Jobs)
 *
 * Route:
 *   GET /api/v1/city-pulse   (public, cached 60s in APCu)
 */

function handleCityPulseEndpoint(string $method, array $segments): void
{
    if ($method !== 'GET') {
        errorResponse('Method not allowed', 405);
    }

    $cacheKey = 'hc_city_pulse_v1';
    if (function_exists('apcu_fetch')) {
        $cached = apcu_fetch($cacheKey, $hit);
        if ($hit && is_array($cached)) {
            successResponse($cached);
            return;
        }
    }

    $db = getDB();

    $rates = $db->query("
        SELECT id, rate_group, code, label_mr, label_en, price_text,
               unit_mr, unit_en, change_text, change_dir, extra_note, image_url,
               source, show_in_ticker, sort_order, updated_at
        FROM city_live_rates
        WHERE is_active = 1
        ORDER BY FIELD(rate_group, 'mandi', 'metal', 'weather', 'custom'), sort_order ASC, id ASC
    ")->fetchAll(PDO::FETCH_ASSOC);

    $mandi = [];
    $metals = [];
    $weather = null;
    $tickerItems = [];
    $lastUpdated = null;

    foreach ($rates as $r) {
        $item = [
            'id' => (int)$r['id'],
            'rate_group' => (string)$r['rate_group'],
            'code' => (string)$r['code'],
            'label_mr' => (string)$r['label_mr'],
            'label_en' => (string)$r['label_en'],
            'price_text' => (string)$r['price_text'],
            'unit_mr' => $r['unit_mr'] !== null ? (string)$r['unit_mr'] : null,
            'unit_en' => $r['unit_en'] !== null ? (string)$r['unit_en'] : null,
            'change_text' => $r['change_text'] !== null ? (string)$r['change_text'] : null,
            'change_dir' => (string)$r['change_dir'],
            'extra_note' => $r['extra_note'] !== null ? (string)$r['extra_note'] : null,
            'image_url' => !empty($r['image_url']) ? (string)$r['image_url'] : null,
            'source' => (string)$r['source'],
            'updated_at' => $r['updated_at'],
        ];
        if (!empty($r['updated_at']) && ($lastUpdated === null || $r['updated_at'] > $lastUpdated)) {
            $lastUpdated = $r['updated_at'];
        }
        if ($r['rate_group'] === 'mandi') $mandi[] = $item;
        elseif ($r['rate_group'] === 'metal') $metals[] = $item;
        elseif ($r['rate_group'] === 'weather') $weather = $item;

        if ((int)$r['show_in_ticker'] === 1) {
            $tickerItems[] = $item;
        }
    }

    $timetables = $db->query("
        SELECT id, mode, route_title_mr, route_title_en, service_name,
               depart_time, frequency_text, platform_or_bay, note_mr
        FROM city_timetables
        WHERE is_active = 1
        ORDER BY FIELD(mode, 'bus', 'train'), sort_order ASC, id ASC
    ")->fetchAll(PDO::FETCH_ASSOC);

    $bhartiAlerts = $db->query("
        SELECT id, title_mr, title_en, department, vacancies_text, last_date, apply_url, updated_at
        FROM city_bharti_alerts
        WHERE is_active = 1
        ORDER BY sort_order ASC, id DESC
        LIMIT 20
    ")->fetchAll(PDO::FETCH_ASSOC);

    $jobs = $db->query("
        SELECT listing_id, title, location, main_image_url, created_at
        FROM listings
        WHERE status = 'active' AND listing_type = 'jobs'
        ORDER BY sort_order ASC, is_featured DESC, listing_id DESC
        LIMIT 20
    ")->fetchAll(PDO::FETCH_ASSOC);
    foreach ($jobs as &$j) {
        $j['listing_id'] = (int)$j['listing_id'];
    }
    unset($j);

    $payload = [
        'ticker_items' => $tickerItems,
        'mandi' => $mandi,
        'metals' => $metals,
        'weather' => $weather,
        'timetables' => $timetables,
        'bharti_alerts' => $bhartiAlerts,
        'jobs' => $jobs,
        'last_updated' => $lastUpdated,
    ];

    if (function_exists('apcu_store')) {
        apcu_store($cacheKey, $payload, 60);
    }

    successResponse($payload);
}
