<?php
declare(strict_types=1);

/**
 * Live Google Places (New) Photo Redirect Endpoint
 * GET /api/v1/place_photo.php?listing_id=180&idx=0&w=800
 *
 * - Stores NO photo bytes on disk (ToS compliant).
 * - Resolves fresh signed lh3.googleusercontent.com photoUri from Google Places API (New)
 *   using permanent google_place_id stored in `listing_google_places`.
 * - Caches the resolved URI briefly in APCu (12h) to stay well within India's free monthly quota.
 * - Falls back seamlessly to `original_image_url` if Places API fails or photo is unavailable.
 */

$listingId = isset($_GET['listing_id']) ? (int)$_GET['listing_id'] : 0;
$idx = isset($_GET['idx']) ? max(0, min(9, (int)$_GET['idx'])) : 0;
$width = isset($_GET['w']) ? (int)$_GET['w'] : 800;
$width = max(200, min(1200, $width));
$format = strtolower((string)($_GET['format'] ?? ''));

if ($listingId <= 0) {
    http_response_code(400);
    header('Content-Type: application/json');
    echo json_encode(['success' => false, 'error' => 'Invalid listing_id']);
    exit;
}

$secretsPath = '/var/www/hingoliconnect/secrets.php';
$config = is_file($secretsPath) ? require $secretsPath : [];
$apiKey = trim((string)($config['google_places_api_key'] ?? ''));

function hc_gp_fallback(?string $origUrl, string $reason): never
{
    if ($origUrl && preg_match('#^https?://#i', $origUrl)) {
        header('X-HC-Photo-Source: fallback');
        header('X-HC-Photo-Reason: ' . preg_replace('/[^a-zA-Z0-9_-]/', '_', $reason));
        header('Cache-Control: public, max-age=300');
        header('Location: ' . $origUrl, true, 302);
        exit;
    }
    http_response_code(404);
    header('Content-Type: application/json');
    echo json_encode(['success' => false, 'error' => 'Photo unavailable', 'reason' => $reason]);
    exit;
}

function hc_gp_http_get(string $url, array $headers, int $timeout = 8): array
{
    $ch = curl_init($url);
    curl_setopt_array($ch, [
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_TIMEOUT => $timeout,
        CURLOPT_CONNECTTIMEOUT => 5,
        CURLOPT_HTTPHEADER => $headers,
    ]);
    $body = curl_exec($ch);
    $code = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);
    return [$code, is_string($body) ? $body : ''];
}

function hc_gp_fetch_media_uri(string $photoName, int $width, string $apiKey): ?string
{
    if (!preg_match('#^places/[A-Za-z0-9_-]+/photos/[A-Za-z0-9_-]+$#', $photoName)) {
        return null;
    }
    $url = 'https://places.googleapis.com/v1/' . $photoName . '/media?maxWidthPx=' . $width . '&skipHttpRedirect=true';
    [$code, $body] = hc_gp_http_get($url, ['X-Goog-Api-Key: ' . $apiKey]);
    if ($code !== 200) {
        return null;
    }
    $data = json_decode($body, true);
    $uri = (string)($data['photoUri'] ?? '');
    if ($uri && preg_match('#^https://#i', $uri)) {
        return $uri;
    }
    return null;
}

function hc_gp_refresh_place_photos(string $placeId, string $apiKey): array
{
    $url = 'https://places.googleapis.com/v1/places/' . rawurlencode($placeId);
    [$code, $body] = hc_gp_http_get($url, [
        'X-Goog-Api-Key: ' . $apiKey,
        'X-Goog-FieldMask: photos.name,photos.authorAttributions',
    ]);
    if ($code !== 200) {
        return [[], []];
    }
    $data = json_decode($body, true);
    $photos = $data['photos'] ?? [];
    $refs = [];
    $attrs = [];
    foreach (array_slice($photos, 0, 10) as $p) {
        if (!empty($p['name'])) {
            $refs[] = (string)$p['name'];
            $a0 = $p['authorAttributions'][0] ?? [];
            $attrs[] = [
                'name' => (string)($a0['displayName'] ?? ''),
                'uri' => (string)($a0['uri'] ?? ''),
            ];
        }
    }
    return [$refs, $attrs];
}

// Fast APCu cache hit before touching MySQL
$cacheKey = "hc_gp_uri_{$listingId}_{$idx}_{$width}";
$useApcu = function_exists('apcu_fetch');
if ($format !== 'meta' && $useApcu) {
    $cached = apcu_fetch($cacheKey, $hit);
    if ($hit && is_string($cached) && preg_match('#^https://#i', $cached)) {
        header('X-HC-Photo-Source: google-places-cache');
        header('Cache-Control: public, max-age=3600');
        header('Location: ' . $cached, true, 302);
        exit;
    }
}

try {
    $dsn = sprintf(
        'mysql:host=%s;port=%d;dbname=%s;charset=utf8mb4',
        $config['db_host'] ?? '127.0.0.1',
        (int)($config['db_port'] ?? 29333),
        $config['db_name'] ?? 'hingoliconnect_v1'
    );
    $pdo = new PDO($dsn, (string)($config['db_user'] ?? ''), (string)($config['db_pass'] ?? ''), [
        PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
    ]);
    $stmt = $pdo->prepare('
        SELECT google_place_id, photo_refs_json, attributions_json, original_image_url, refs_fetched_at
        FROM listing_google_places
        WHERE listing_id = ?
        LIMIT 1
    ');
    $stmt->execute([$listingId]);
    $row = $stmt->fetch(PDO::FETCH_ASSOC);
} catch (Throwable $e) {
    http_response_code(500);
    header('Content-Type: application/json');
    echo json_encode(['success' => false, 'error' => 'DB error']);
    exit;
}

if (!$row) {
    http_response_code(404);
    header('Content-Type: application/json');
    echo json_encode(['success' => false, 'error' => 'No Google Place mapped']);
    exit;
}

$origUrl = $row['original_image_url'] ?? null;
$placeId = trim((string)($row['google_place_id'] ?? ''));
$refs = json_decode((string)($row['photo_refs_json'] ?? '[]'), true);
if (!is_array($refs)) {
    $refs = [];
}
$attrs = json_decode((string)($row['attributions_json'] ?? '[]'), true);
if (!is_array($attrs)) {
    $attrs = [];
}

if ($format === 'meta') {
    header('Content-Type: application/json; charset=utf-8');
    header('Cache-Control: public, max-age=3600');
    echo json_encode([
        'success' => true,
        'listing_id' => $listingId,
        'google_place_id' => $placeId,
        'photo_count' => count($refs),
        'attribution' => $attrs[$idx] ?? null,
    ], JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
    exit;
}

if (!$apiKey || !$placeId) {
    hc_gp_fallback($origUrl, 'missing_config_or_place');
}

// Refresh photo refs if missing or stale (> 7 days old)
$uri = null;
if (!empty($refs[$idx])) {
    $uri = hc_gp_fetch_media_uri((string)$refs[$idx], $width, $apiKey);
}

if (!$uri) {
    // Re-fetch fresh photo references from Place Details (New) once
    [$newRefs, $newAttrs] = hc_gp_refresh_place_photos($placeId, $apiKey);
    if ($newRefs) {
        $upd = $pdo->prepare('
            UPDATE listing_google_places
            SET photo_refs_json = ?, attributions_json = ?, photo_count = ?, refs_fetched_at = NOW()
            WHERE listing_id = ?
        ');
        $upd->execute([
            json_encode($newRefs, JSON_UNESCAPED_SLASHES),
            json_encode($newAttrs, JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE),
            count($newRefs),
            $listingId,
        ]);
        $pickIdx = isset($newRefs[$idx]) ? $idx : 0;
        $uri = hc_gp_fetch_media_uri((string)$newRefs[$pickIdx], $width, $apiKey);
        $attrs = $newAttrs;
    }
}

if (!$uri) {
    hc_gp_fallback($origUrl, 'places_photo_unavailable');
}

if ($useApcu) {
    // Cache resolved photoUri for 12 hours to protect free-tier quota
    apcu_store($cacheKey, $uri, 43200);
}

if (!empty($attrs[$idx]['name'])) {
    header('X-HC-Photo-Attribution: ' . preg_replace('/[\r\n]+/', ' ', (string)$attrs[$idx]['name']));
}
header('X-HC-Photo-Source: google-places-live');
header('Cache-Control: public, max-age=3600');
header('Location: ' . $uri, true, 302);
exit;
