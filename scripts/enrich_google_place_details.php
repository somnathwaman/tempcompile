<?php
/**
 * One-time enrichment script: fetches Place Details (Enterprise SKU, NO editorialSummary/Atmosphere)
 * for unique verified `applied` rows in `listing_google_places` (skips rows already fetched).
 * Only fills MISSING phone/website in `business_listings` (never overwrites owner-entered values).
 *
 * Usage: sudo -n php8.3 scripts/enrich_google_place_details.php
 */
declare(strict_types=1);

$cfg = require '/var/www/hingoliconnect/secrets.php';
$apiKey = (string)($cfg['google_places_api_key'] ?? '');
if ($apiKey === '') {
    fwrite(STDERR, "ERROR: google_places_api_key missing in secrets.php\n");
    exit(1);
}

$pdo = new PDO(
    "mysql:host={$cfg['db_host']};port={$cfg['db_port']};dbname={$cfg['db_name']};charset=utf8mb4",
    $cfg['db_user'],
    $cfg['db_pass'],
    [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION, PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC]
);

$fieldMask = 'displayName,formattedAddress,nationalPhoneNumber,websiteUri,regularOpeningHours.weekdayDescriptions,rating,userRatingCount,primaryTypeDisplayName,googleMapsUri';

$places = $pdo->query("
    SELECT DISTINCT google_place_id
    FROM listing_google_places
    WHERE match_status = 'applied'
      AND google_place_id IS NOT NULL
      AND google_place_id != ''
      AND details_fetched_at IS NULL
    ORDER BY google_place_id ASC
")->fetchAll(PDO::FETCH_COLUMN);

$total = count($places);
echo "Unique un-fetched applied Google Place IDs: {$total}\n";
if ($total === 0) {
    exit(0);
}

$updGp = $pdo->prepare("
    UPDATE listing_google_places
    SET primary_type = ?,
        phone_national = ?,
        website_url = ?,
        google_rating = ?,
        google_review_count = ?,
        opening_hours_json = ?,
        google_maps_uri = ?,
        matched_address = COALESCE(NULLIF(?, ''), matched_address),
        details_fetched_at = NOW()
    WHERE google_place_id = ? AND match_status = 'applied'
");

$findListings = $pdo->prepare("
    SELECT listing_id FROM listing_google_places
    WHERE google_place_id = ? AND match_status = 'applied'
");
$fillBizPhone = $pdo->prepare("
    UPDATE business_listings
    SET business_phone = ?
    WHERE listing_id = ? AND (business_phone IS NULL OR TRIM(business_phone) = '')
");
$fillBizWeb = $pdo->prepare("
    UPDATE business_listings
    SET website_url = ?
    WHERE listing_id = ? AND (website_url IS NULL OR TRIM(website_url) = '')
");

$ok = 0; $err = 0; $filledPhone = 0; $filledWeb = 0; $withHours = 0; $withRating = 0;

foreach ($places as $idx => $placeId) {
    $ch = curl_init('https://places.googleapis.com/v1/places/' . rawurlencode((string)$placeId));
    curl_setopt_array($ch, [
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_TIMEOUT => 15,
        CURLOPT_HTTPHEADER => [
            'X-Goog-Api-Key: ' . $apiKey,
            'X-Goog-FieldMask: ' . $fieldMask,
        ],
    ]);
    $raw = curl_exec($ch);
    $code = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);

    if ($code !== 200 || !is_string($raw)) {
        $err++;
        fwrite(STDERR, "FAIL [{$idx}/{$total}] {$placeId} HTTP {$code}\n");
        continue;
    }

    $d = json_decode($raw, true);
    if (!is_array($d)) {
        $err++;
        continue;
    }

    $type = isset($d['primaryTypeDisplayName']['text']) ? mb_substr(trim((string)$d['primaryTypeDisplayName']['text']), 0, 100) : null;
    $phone = isset($d['nationalPhoneNumber']) ? mb_substr(trim((string)$d['nationalPhoneNumber']), 0, 40) : null;
    $web = isset($d['websiteUri']) ? mb_substr(trim((string)$d['websiteUri']), 0, 500) : null;
    $rating = isset($d['rating']) && is_numeric($d['rating']) ? round((float)$d['rating'], 1) : null;
    $revCnt = isset($d['userRatingCount']) && is_numeric($d['userRatingCount']) ? (int)$d['userRatingCount'] : null;
    $hoursArr = $d['regularOpeningHours']['weekdayDescriptions'] ?? [];
    $hoursJson = (!empty($hoursArr) && is_array($hoursArr)) ? json_encode(array_values($hoursArr), JSON_UNESCAPED_UNICODE) : null;
    $mapsUri = isset($d['googleMapsUri']) ? mb_substr(trim((string)$d['googleMapsUri']), 0, 500) : null;
    $addr = isset($d['formattedAddress']) ? trim((string)$d['formattedAddress']) : '';

    $updGp->execute([$type, $phone, $web, $rating, $revCnt, $hoursJson, $mapsUri, $addr, $placeId]);

    if ($hoursJson !== null) $withHours++;
    if ($rating !== null) $withRating++;

    // Fill ONLY missing fields in business_listings
    $findListings->execute([$placeId]);
    foreach ($findListings->fetchAll(PDO::FETCH_COLUMN) as $lid) {
        if ($phone !== null && $phone !== '') {
            $fillBizPhone->execute([$phone, (int)$lid]);
            if ($fillBizPhone->rowCount() > 0) $filledPhone++;
        }
        if ($web !== null && $web !== '') {
            $fillBizWeb->execute([$web, (int)$lid]);
            if ($fillBizWeb->rowCount() > 0) $filledWeb++;
        }
    }

    $ok++;
    if (($idx + 1) % 30 === 0 || ($idx + 1) === $total) {
        echo "Progress: " . ($idx + 1) . "/{$total} (ok={$ok}, err={$err}, ratings={$withRating}, hours={$withHours})\n";
    }
    usleep(80_000); // gentle pacing (~12 req/s)
}

echo "DONE ok={$ok} err={$err} withRating={$withRating} withHours={$withHours} filledPhone={$filledPhone} filledWeb={$filledWeb}\n";
