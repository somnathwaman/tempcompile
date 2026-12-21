<?php
declare(strict_types=1);

/**
 * CLI tool: Match Hingoli Connect listings to Google Places (New) IDs and photos.
 * Reads runtime credentials from /var/www/hingoliconnect/secrets.php (zero secrets in repo).
 *
 * Usage:
 *   sudo php scripts/match_google_places.php --bucket=priority --limit=100
 *   sudo php scripts/match_google_places.php --bucket=all --limit=400 --skip-existing
 *   sudo php scripts/match_google_places.php --apply --min-score=0.55
 *   sudo php scripts/match_google_places.php --rollback
 */

if (PHP_SAPI !== 'cli') {
    fwrite(STDERR, "CLI only\n");
    exit(1);
}

$opts = getopt('', ['bucket:', 'limit:', 'skip-existing', 'apply', 'sync-gallery', 'max-gallery:', 'min-score:', 'rollback', 'force']);
$bucket = (string)($opts['bucket'] ?? 'priority');
$limit = isset($opts['limit']) ? max(1, (int)$opts['limit']) : 100;
$skipExisting = array_key_exists('skip-existing', $opts);
$doApply = array_key_exists('apply', $opts);
$doSyncGallery = array_key_exists('sync-gallery', $opts);
$maxGallery = isset($opts['max-gallery']) ? max(0, min(9, (int)$opts['max-gallery'])) : 5;
$doRollback = array_key_exists('rollback', $opts);
$force = array_key_exists('force', $opts);
$minScore = isset($opts['min-score']) ? (float)$opts['min-score'] : 0.50;

$config = require '/var/www/hingoliconnect/secrets.php';
$apiKey = trim((string)($config['google_places_api_key'] ?? ''));
if (!$apiKey) {
    fwrite(STDERR, "Missing google_places_api_key in secrets.php\n");
    exit(1);
}
if (($config['db_name'] ?? '') !== 'hingoliconnect_v1') {
    fwrite(STDERR, "Safety guard: unexpected DB name\n");
    exit(1);
}

$pdo = new PDO(
    sprintf('mysql:host=%s;port=%d;dbname=%s;charset=utf8mb4', $config['db_host'], $config['db_port'], $config['db_name']),
    $config['db_user'],
    $config['db_pass'],
    [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION]
);

if ($doRollback) {
    $rows = $pdo->query("SELECT listing_id, original_image_url FROM listing_google_places WHERE match_status = 'applied'")->fetchAll(PDO::FETCH_ASSOC);
    $updL = $pdo->prepare("UPDATE listings SET main_image_url = ? WHERE listing_id = ?");
    $delImg = $pdo->prepare("DELETE FROM listing_images WHERE listing_id = ? AND image_url LIKE '%/api/v1/place_photo.php%'");
    $updG = $pdo->prepare("UPDATE listing_google_places SET match_status = 'matched', applied_at = NULL WHERE listing_id = ?");
    foreach ($rows as $r) {
        $updL->execute([$r['original_image_url'], $r['listing_id']]);
        $delImg->execute([$r['listing_id']]);
        $updG->execute([$r['listing_id']]);
    }
    echo "ROLLED_BACK: " . count($rows) . "\n";
    exit(0);
}

function sync_google_gallery(PDO $pdo, int $listingId, int $photoCount, string $attrsJson, int $maxGallery): int
{
    // Remove only previous Google Places proxy rows; never touch owner-uploaded images.
    $pdo->prepare("DELETE FROM listing_images WHERE listing_id = ? AND image_url LIKE '%/api/v1/place_photo.php%'")
        ->execute([$listingId]);
    if ($photoCount <= 1 || $maxGallery <= 0) {
        return 0;
    }
    $attrs = json_decode($attrsJson, true);
    if (!is_array($attrs)) $attrs = [];
    $nextOrder = (int)$pdo->query("SELECT COALESCE(MAX(sort_order), -1) + 1 FROM listing_images WHERE listing_id = {$listingId}")->fetchColumn();
    $ins = $pdo->prepare("
        INSERT INTO listing_images (listing_id, image_url, thumbnail_url, sort_order, image_type, alt_text)
        VALUES (?, ?, ?, ?, 'gallery', ?)
    ");
    $added = 0;
    $lastIdx = min($photoCount - 1, $maxGallery);
    for ($i = 1; $i <= $lastIdx; $i++) {
        // Use same w=800 for both image_url and thumbnail_url to halve Places API quota usage
        $url = "https://hingoliconnect.in/api/v1/place_photo.php?listing_id={$listingId}&idx={$i}&w=800";
        $author = trim((string)($attrs[$i]['name'] ?? ''));
        $alt = $author ? "Photo by {$author} (Google)" : 'Google Business photo';
        $ins->execute([$listingId, $url, $url, $nextOrder + $added, mb_substr($alt, 0, 250)]);
        $added++;
    }
    return $added;
}

if ($doSyncGallery) {
    $rows = $pdo->query("
        SELECT listing_id, photo_count, COALESCE(attributions_json, '[]') AS attributions_json, matched_name
        FROM listing_google_places
        WHERE match_status = 'applied' AND photo_count > 1
        ORDER BY listing_id
    ")->fetchAll(PDO::FETCH_ASSOC);
    $totalAdded = 0;
    foreach ($rows as $r) {
        $added = sync_google_gallery($pdo, (int)$r['listing_id'], (int)$r['photo_count'], (string)$r['attributions_json'], $maxGallery);
        $totalAdded += $added;
        echo "GALLERY\t{$r['listing_id']}\t+{$added}\t{$r['matched_name']}\n";
    }
    echo "TOTAL_GALLERY_LISTINGS: " . count($rows) . " | TOTAL_GALLERY_PHOTOS_ADDED: {$totalAdded}\n";
    exit(0);
}

if ($doApply) {
    $stmt = $pdo->prepare("
        SELECT gp.listing_id, gp.matched_name, gp.match_score, gp.distance_km, gp.photo_count,
               COALESCE(gp.attributions_json, '[]') AS attributions_json, gp.original_image_url
        FROM listing_google_places gp
        WHERE gp.match_status = 'matched'
          AND gp.google_place_id IS NOT NULL
          AND gp.photo_count > 0
          AND gp.match_score >= ?
        ORDER BY gp.listing_id
    ");
    $stmt->execute([$minScore]);
    $rows = $stmt->fetchAll(PDO::FETCH_ASSOC);
    $updL = $pdo->prepare("UPDATE listings SET main_image_url = ?, updated_at = NOW() WHERE listing_id = ?");
    $updG = $pdo->prepare("UPDATE listing_google_places SET match_status = 'applied', applied_at = NOW() WHERE listing_id = ?");
    $applied = 0;
    $galleryAdded = 0;
    foreach ($rows as $r) {
        $id = (int)$r['listing_id'];
        $proxyUrl = "https://hingoliconnect.in/api/v1/place_photo.php?listing_id={$id}&idx=0&w=800";
        $updL->execute([$proxyUrl, $id]);
        $updG->execute([$id]);
        $gCount = sync_google_gallery($pdo, $id, (int)$r['photo_count'], (string)$r['attributions_json'], $maxGallery);
        $galleryAdded += $gCount;
        $applied++;
        echo "APPLIED\t{$id}\tscore={$r['match_score']}\tdist={$r['distance_km']}km\tp=1+{$gCount}\t{$r['matched_name']}\n";
    }
    echo "TOTAL_APPLIED: {$applied} | TOTAL_GALLERY_PHOTOS_ADDED: {$galleryAdded}\n";
    exit(0);
}

function haversine_km(float $lat1, float $lng1, float $lat2, float $lng2): float
{
    $r = 6371.0;
    $dLat = deg2rad($lat2 - $lat1);
    $dLng = deg2rad($lng2 - $lng1);
    $a = sin($dLat / 2) ** 2 + cos(deg2rad($lat1)) * cos(deg2rad($lat2)) * sin($dLng / 2) ** 2;
    return 2 * $r * asin(min(1.0, sqrt($a)));
}

function normalize_tokens(string $s): array
{
    // Strip noise punctuation & common generic suffixes in brackets or after em-dash
    $s = mb_strtolower($s, 'UTF-8');
    $s = preg_replace('/\([^)]*\)/u', ' ', $s);
    $s = preg_replace('/[^a-z0-9\x{0900}-\x{097F}\s]/u', ' ', $s);
    $stop = [
        'hingoli', 'maharashtra', 'and', 'the', 'of', 'in', 'near', 'opp', 'by', 'for',
        'shop', 'store', 'center', 'centre', 'services', 'service', 'works', 'agency',
        'agencies', 'pvt', 'ltd', 'llp', 'co', 'shree', 'shri', 'sri', 'new', 'old',
        'pure', 'veg', 'family', 'restaurant', 'hotel', 'lodge', 'lodging', 'pg', 'rooms',
    ];
    $parts = preg_split('/\s+/u', trim($s)) ?: [];
    $all = [];
    $core = [];
    foreach ($parts as $p) {
        if (mb_strlen($p) < 2) continue;
        $all[$p] = true;
        if (!in_array($p, $stop, true)) {
            $core[$p] = true;
        }
    }
    return [array_keys($all), array_keys($core)];
}

function compute_match_score(string $title, string $googleName): float
{
    $tClean = trim(preg_replace('/\s+/u', ' ', mb_strtolower(preg_replace('/\([^)]*\)/u', ' ', $title), 'UTF-8')));
    $gClean = trim(preg_replace('/\s+/u', ' ', mb_strtolower(preg_replace('/\([^)]*\)/u', ' ', $googleName), 'UTF-8')));
    if ($tClean === '' || $gClean === '') return 0.0;

    // Strip leading job role prefix like "Telecaller / Loan Executive — "
    if (str_contains($tClean, '—')) {
        $parts = explode('—', $tClean);
        $tClean = trim(end($parts));
    }

    similar_text($tClean, $gClean, $pct);
    $simScore = $pct / 100.0;

    [$tAll, $tCore] = normalize_tokens($tClean);
    [$gAll, $gCore] = normalize_tokens($gClean);

    if (empty($tCore)) $tCore = $tAll;
    if (empty($gCore)) $gCore = $gAll;

    $interCore = count(array_intersect($tCore, $gCore));
    $coreRecall = count($tCore) > 0 ? $interCore / count($tCore) : 0.0;
    $corePrec = count($gCore) > 0 ? $interCore / count($gCore) : 0.0;

    $interAll = count(array_intersect($tAll, $gAll));
    $unionAll = count(array_unique(array_merge($tAll, $gAll)));
    $jaccardAll = $unionAll > 0 ? $interAll / $unionAll : 0.0;

    $contains = (str_contains($gClean, $tClean) || str_contains($tClean, $gClean)) ? 1.0 : 0.0;

    // Weighted blend tuned for Indian local business names (e.g. spelling variants Udpi/Udupi)
    $score = max(
        $simScore * 0.45 + $coreRecall * 0.40 + $jaccardAll * 0.15,
        $coreRecall * 0.55 + $corePrec * 0.25 + $simScore * 0.20,
        $contains * 0.80 + $corePrec * 0.20
    );

    return round(min(1.0, $score), 3);
}

function search_google_place(string $query, float $biasLat, float $biasLng, string $apiKey): array
{
    $ch = curl_init('https://places.googleapis.com/v1/places:searchText');
    curl_setopt_array($ch, [
        CURLOPT_POST => true,
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_TIMEOUT => 15,
        CURLOPT_HTTPHEADER => [
            'Content-Type: application/json',
            'X-Goog-Api-Key: ' . $apiKey,
            'X-Goog-FieldMask: places.id,places.displayName,places.formattedAddress,places.location,places.photos.name,places.photos.authorAttributions',
        ],
        CURLOPT_POSTFIELDS => json_encode([
            'textQuery' => $query,
            'maxResultCount' => 3,
            'locationBias' => [
                'circle' => [
                    'center' => ['latitude' => $biasLat, 'longitude' => $biasLng],
                    'radius' => 30000.0,
                ],
            ],
        ]),
    ]);
    $res = curl_exec($ch);
    $code = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);
    if ($code !== 200) {
        return ['error' => "HTTP {$code}", 'places' => []];
    }
    $data = json_decode((string)$res, true);
    return ['error' => null, 'places' => is_array($data['places'] ?? null) ? $data['places'] : []];
}

// Fetch target listings
if ($bucket === 'priority') {
    $sql = "
        SELECT l.listing_id, l.listing_type, l.title, COALESCE(l.location, '') AS location,
               COALESCE(l.city, 'Hingoli') AS city, l.latitude, l.longitude, l.main_image_url,
               CASE
                 WHEN l.main_image_url IS NULL OR TRIM(l.main_image_url) = '' THEN 'MISSING'
                 WHEN l.main_image_url LIKE '%/vc_%' THEN 'VCARD'
                 ELSE 'DUPLICATE'
               END AS bucket
        FROM listings l
        WHERE l.status = 'active'
          AND COALESCE(l.main_image_url, '') NOT LIKE '%/api/v1/place_photo.php%'
          AND (
            l.main_image_url IS NULL OR TRIM(l.main_image_url) = ''
            OR l.main_image_url LIKE '%/vc_%'
            OR l.main_image_url IN (
              SELECT main_image_url FROM listings
              WHERE status IN ('active','pending') AND main_image_url IS NOT NULL AND TRIM(main_image_url) != ''
              GROUP BY main_image_url HAVING COUNT(*) > 1
            )
          )
        ORDER BY FIELD(bucket, 'MISSING', 'DUPLICATE', 'VCARD'), l.listing_id
        LIMIT {$limit}
    ";
} else {
    $sql = "
        SELECT l.listing_id, l.listing_type, l.title, COALESCE(l.location, '') AS location,
               COALESCE(l.city, 'Hingoli') AS city, l.latitude, l.longitude, l.main_image_url,
               'ALL' AS bucket
        FROM listings l
        WHERE l.status = 'active'
          AND l.listing_type IN ('business','services','jobs')
          AND COALESCE(l.main_image_url, '') NOT LIKE '%/api/v1/place_photo.php%'
        ORDER BY l.listing_id
        LIMIT {$limit}
    ";
}

$listings = $pdo->query($sql)->fetchAll(PDO::FETCH_ASSOC);
$hingoliLat = 19.7157;
$hingoliLng = 77.1494;

$upsert = $pdo->prepare("
    INSERT INTO listing_google_places (
        listing_id, google_place_id, matched_name, matched_address, matched_lat, matched_lng,
        distance_km, match_score, photo_count, photo_refs_json, attributions_json,
        original_image_url, bucket, match_status, match_notes, refs_fetched_at
    ) VALUES (
        ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW()
    ) ON DUPLICATE KEY UPDATE
        google_place_id = VALUES(google_place_id),
        matched_name = VALUES(matched_name),
        matched_address = VALUES(matched_address),
        matched_lat = VALUES(matched_lat),
        matched_lng = VALUES(matched_lng),
        distance_km = VALUES(distance_km),
        match_score = VALUES(match_score),
        photo_count = VALUES(photo_count),
        photo_refs_json = VALUES(photo_refs_json),
        attributions_json = VALUES(attributions_json),
        bucket = VALUES(bucket),
        match_status = VALUES(match_status),
        match_notes = VALUES(match_notes),
        refs_fetched_at = NOW()
");

$existingCheck = $pdo->prepare("SELECT match_status FROM listing_google_places WHERE listing_id = ?");
$stats = ['matched' => 0, 'rejected' => 0, 'no_match' => 0, 'error' => 0, 'skipped' => 0];

foreach ($listings as $l) {
    $id = (int)$l['listing_id'];
    if ($skipExisting && !$force) {
        $existingCheck->execute([$id]);
        $ex = $existingCheck->fetchColumn();
        if ($ex !== false) {
            $stats['skipped']++;
            continue;
        }
    }

    $title = trim((string)$l['title']);
    // Skip obvious placeholder titles
    if (preg_match('/^User\d+_/i', $title) || mb_strlen($title) < 3) {
        $upsert->execute([$id, null, null, null, null, null, null, 0, 0, null, null, $l['main_image_url'], $l['bucket'], 'rejected', 'placeholder_title']);
        $stats['rejected']++;
        echo "REJECT\t{$id}\tplaceholder\t{$title}\n";
        continue;
    }

    // Clean query title
    $qTitle = $title;
    if (str_contains($qTitle, '—')) {
        $parts = explode('—', $qTitle);
        $qTitle = trim(end($parts));
    }
    $qTitle = trim(preg_replace('/\([^)]*\)/u', ' ', $qTitle));
    $city = trim((string)$l['city']) ?: 'Hingoli';
    $isNearbyTown = preg_match('/\b(jintur|parbhani|basmath|basmat|kalamnuri|aundha|sengaon|wasmat)\b/i', $title . ' ' . $l['location'] . ' ' . $city);
    $maxDistKm = $isNearbyTown ? 80.0 : 40.0;
    $query = trim("{$qTitle} {$city} Maharashtra");

    $biasLat = (is_numeric($l['latitude']) && (float)$l['latitude'] > 17 && (float)$l['latitude'] < 22) ? (float)$l['latitude'] : $hingoliLat;
    $biasLng = (is_numeric($l['longitude']) && (float)$l['longitude'] > 74 && (float)$l['longitude'] < 80) ? (float)$l['longitude'] : $hingoliLng;

    $resp = search_google_place($query, $biasLat, $biasLng, $apiKey);
    if ($resp['error']) {
        $upsert->execute([$id, null, null, null, null, null, null, 0, 0, null, null, $l['main_image_url'], $l['bucket'], 'error', $resp['error']]);
        $stats['error']++;
        echo "ERR\t{$id}\t{$resp['error']}\t{$title}\n";
        continue;
    }

    if (empty($resp['places'])) {
        $upsert->execute([$id, null, null, null, null, null, null, 0, 0, null, null, $l['main_image_url'], $l['bucket'], 'no_match', 'empty_results']);
        $stats['no_match']++;
        echo "NOMATCH\t{$id}\t{$title}\n";
        continue;
    }

    // Score top candidates and pick best nearby match with photos
    $best = null;
    foreach ($resp['places'] as $cand) {
        $cName = (string)($cand['displayName']['text'] ?? '');
        $cAddr = (string)($cand['formattedAddress'] ?? '');
        $cLat = (float)($cand['location']['latitude'] ?? 0);
        $cLng = (float)($cand['location']['longitude'] ?? 0);
        $distKm = ($cLat && $cLng) ? round(haversine_km($hingoliLat, $hingoliLng, $cLat, $cLng), 2) : 999.0;
        $score = compute_match_score($title, $cName);
        $pCount = count($cand['photos'] ?? []);
        $inRange = ($distKm <= $maxDistKm);
        $rank = ($inRange ? 10.0 : 0.0) + ($pCount > 0 ? 1.0 : 0.0) + $score;

        if (!$best || $rank > $best['rank']) {
            $best = [
                'rank' => $rank,
                'place_id' => (string)($cand['id'] ?? ''),
                'name' => $cName,
                'addr' => $cAddr,
                'lat' => $cLat ?: null,
                'lng' => $cLng ?: null,
                'dist' => $distKm,
                'score' => $score,
                'photos' => $cand['photos'] ?? [],
                'in_range' => $inRange,
            ];
        }
    }

    $refs = [];
    $attrs = [];
    foreach (array_slice($best['photos'], 0, 10) as $p) {
        if (!empty($p['name'])) {
            $refs[] = (string)$p['name'];
            $a0 = $p['authorAttributions'][0] ?? [];
            $attrs[] = [
                'name' => (string)($a0['displayName'] ?? ''),
                'uri' => (string)($a0['uri'] ?? ''),
            ];
        }
    }

    $status = 'matched';
    $note = 'ok';
    if (!$best['in_range']) {
        $status = 'rejected';
        $note = "too_far_{$best['dist']}km";
    } elseif ($best['score'] < $minScore) {
        $status = 'rejected';
        $note = "low_score_{$best['score']}";
    } elseif (count($refs) === 0) {
        $status = 'rejected';
        $note = 'no_photos';
    }

    $upsert->execute([
        $id, $best['place_id'], $best['name'], $best['addr'], $best['lat'], $best['lng'],
        $best['dist'], $best['score'], count($refs),
        $refs ? json_encode($refs, JSON_UNESCAPED_SLASHES) : null,
        $attrs ? json_encode($attrs, JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE) : null,
        $l['main_image_url'], $l['bucket'], $status, $note,
    ]);
    $stats[$status]++;
    $tag = strtoupper($status);
    echo "{$tag}\t{$id}\t{$l['bucket']}\ts={$best['score']}\td={$best['dist']}km\tp=" . count($refs) . "\t{$title}  ==>  {$best['name']}\n";
    usleep(120000); // gentle rate limit (~8 qps)
}

echo "\nSUMMARY: " . json_encode($stats) . "\n";
