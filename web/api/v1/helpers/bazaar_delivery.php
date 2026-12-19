<?php
declare(strict_types=1);

/**
 * Backend-managed Bazaar Delivery Timeframe helper (IST Asia/Kolkata).
 * Global defaults live in app_config (bazaar_delivery_*).
 * Per-product overrides live in shop_products (delivery_eta_en, delivery_eta_mr, delivery_cutoff_time).
 */
function hc_bazaar_delivery_format_cutoff(string $hhmm): array {
    $parts = explode(':', trim($hhmm));
    $hour = isset($parts[0]) ? max(0, min(23, (int)$parts[0])) : 17;
    $min = isset($parts[1]) ? max(0, min(59, (int)$parts[1])) : 0;

    $tz = new DateTimeZone('Asia/Kolkata');
    $now = new DateTimeImmutable('now', $tz);
    $cutoffToday = $now->setTime($hour, $min, 0);
    $isToday = $now < $cutoffToday;

    $h12 = $hour % 12 === 0 ? 12 : $hour % 12;
    $ampm = $hour >= 12 ? 'PM' : 'AM';
    $timeEn = $min > 0 ? sprintf('%d:%02d %s', $h12, $min, $ampm) : sprintf('%d %s', $h12, $ampm);

    $slotMr = $hour < 12 ? 'सकाळी' : ($hour < 16 ? 'दुपारी' : ($hour < 20 ? 'संध्याकाळी' : 'रात्री'));
    $timeMr = $min > 0 ? sprintf('%s %d:%02d वाजेपर्यंत', $slotMr, $h12, $min) : sprintf('%s %d वाजेपर्यंत', $slotMr, $h12);

    $dayEn = $isToday ? 'Today' : 'Tomorrow';
    $dayMr = $isToday ? 'आज' : 'उद्या';

    return [
        'en' => "Arriving by $timeEn $dayEn",
        'mr' => "$dayMr $timeMr डिलिव्हरी",
        'is_today' => $isToday,
    ];
}

function hc_get_bazaar_delivery_config(): array {
    static $cached = null;
    if ($cached !== null) return $cached;

    $db = getDB();
    $defaults = [
        'bazaar_delivery_eta_en' => 'Arriving by 5 PM',
        'bazaar_delivery_eta_mr' => 'संध्याकाळी 5 वाजेपर्यंत डिलिव्हरी',
        'bazaar_delivery_cutoff_time' => '17:00',
        'bazaar_delivery_fee_label_en' => 'Free Delivery',
        'bazaar_delivery_fee_label_mr' => 'मोफत डिलिव्हरी',
    ];
    try {
        $stmt = $db->query("SELECT config_key, config_value FROM app_config WHERE config_key LIKE 'bazaar_delivery_%'");
        foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $row) {
            $defaults[$row['config_key']] = (string)$row['config_value'];
        }
    } catch (Throwable $ignore) {}

    $cutoff = trim($defaults['bazaar_delivery_cutoff_time']);
    if (preg_match('/^\d{1,2}:\d{2}$/', $cutoff)) {
        $resolved = hc_bazaar_delivery_format_cutoff($cutoff);
        $resolvedEn = $resolved['en'];
        $resolvedMr = $resolved['mr'];
        $isToday = $resolved['is_today'];
    } else {
        $resolvedEn = $defaults['bazaar_delivery_eta_en'];
        $resolvedMr = $defaults['bazaar_delivery_eta_mr'];
        $isToday = true;
    }

    $cached = [
        'eta_en' => $defaults['bazaar_delivery_eta_en'],
        'eta_mr' => $defaults['bazaar_delivery_eta_mr'],
        'cutoff_time' => $cutoff ?: null,
        'fee_label_en' => $defaults['bazaar_delivery_fee_label_en'],
        'fee_label_mr' => $defaults['bazaar_delivery_fee_label_mr'],
        'resolved_label_en' => $resolvedEn,
        'resolved_label_mr' => $resolvedMr,
        'is_today' => $isToday,
    ];
    return $cached;
}

function hc_resolve_product_delivery_labels(array $product): array {
    $cutoff = trim((string)($product['delivery_cutoff_time'] ?? ''));
    if (preg_match('/^\d{1,2}:\d{2}$/', $cutoff)) {
        $fmt = hc_bazaar_delivery_format_cutoff($cutoff);
        return ['en' => $fmt['en'], 'mr' => $fmt['mr']];
    }
    $en = trim((string)($product['delivery_eta_en'] ?? ''));
    $mr = trim((string)($product['delivery_eta_mr'] ?? ''));
    if ($en !== '' || $mr !== '') {
        return [
            'en' => $en !== '' ? $en : $mr,
            'mr' => $mr !== '' ? $mr : $en,
        ];
    }
    $cfg = hc_get_bazaar_delivery_config();
    return ['en' => $cfg['resolved_label_en'], 'mr' => $cfg['resolved_label_mr']];
}

function handleBazaarRoutes(string $method, array $segments): void {
    $sub = $segments[0] ?? '';
    if ($method === 'GET' && $sub === 'delivery-config') {
        successResponse(hc_get_bazaar_delivery_config());
        return;
    }
    errorResponse('Bazaar route not found', 404);
}
