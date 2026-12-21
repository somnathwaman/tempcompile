<?php
declare(strict_types=1);

/**
 * Trackable Marketing Redirect Endpoint (Google Play Install Referrer + Click Analytics)
 *
 * Public redirect:
 *   GET  /r/<slug>  (rewritten to /api/v1/r.php?code=<slug>)
 *   - Auto-creates unknown valid slugs ([a-z0-9][a-z0-9_-]{1,49}) so marketing staff can
 *     spin up unlimited unique links immediately (e.g. /r/raju, /r/gandhi-chowk).
 *   - Filters WhatsApp / Facebook / Telegram / search link-preview bots into bot_click_count.
 *   - Redirects 302 directly to Google Play Store WITH Play Install Referrer UTM parameters.
 *
 * Admin stats / create (requires X-Admin-Key matching secrets.php admin_api_key):
 *   GET  /api/v1/r.php?action=stats
 *   POST /api/v1/r.php?action=create   {slug, label, owner_name, target_app}
 *
 * First-open install attribution hook (for Android InstallReferrerClient):
 *   POST /api/v1/r.php?action=install  {slug, device_id, target_app}
 */

$secretsPath = '/var/www/hingoliconnect/secrets.php';
$config = is_file($secretsPath) ? require $secretsPath : [];

$PLAY_PACKAGES = [
    'connect' => 'com.hingoli.hub',
    'partner' => 'com.hellohingoli.info',
];

function hc_ml_pdo(array $config): PDO
{
    $dsn = sprintf(
        'mysql:host=%s;port=%d;dbname=%s;charset=utf8mb4',
        $config['db_host'] ?? '127.0.0.1',
        (int)($config['db_port'] ?? 29333),
        $config['db_name'] ?? 'hingoliconnect_v1'
    );
    return new PDO($dsn, (string)($config['db_user'] ?? ''), (string)($config['db_pass'] ?? ''), [
        PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
    ]);
}

function hc_ml_json(array $payload, int $status = 200): never
{
    http_response_code($status);
    header('Content-Type: application/json; charset=utf-8');
    header('Cache-Control: no-store');
    echo json_encode($payload, JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
    exit;
}

function hc_ml_is_admin(array $config): bool
{
    $expected = (string)($config['admin_api_key'] ?? '');
    if ($expected === '') return false;
    $provided = (string)($_SERVER['HTTP_X_ADMIN_KEY'] ?? '');
    return $provided !== '' && hash_equals($expected, $provided);
}

function hc_ml_build_play_url(array $link, array $packages): string
{
    if (!empty($link['custom_url']) && preg_match('#^https://#i', (string)$link['custom_url'])) {
        return (string)$link['custom_url'];
    }
    $target = ($link['target_app'] ?? 'connect') === 'partner' ? 'partner' : 'connect';
    $pkg = $packages[$target];
    $ref = http_build_query([
        'utm_source' => $link['utm_source'] ?: 'hc_marketing',
        'utm_medium' => $link['utm_medium'] ?: 'referral',
        'utm_campaign' => $link['utm_campaign'] ?: $link['slug'],
    ]);
    return "https://play.google.com/store/apps/details?id={$pkg}&referrer=" . rawurlencode($ref);
}

function hc_ml_detect_bot(string $ua): bool
{
    if ($ua === '') return false;
    return (bool)preg_match(
        '/whatsapp|facebookexternalhit|facebot|twitterbot|telegrambot|slackbot|discordbot|linkedinbot|googlebot|bingbot|crawler|spider|preview|curl|python-requests|wget|headless/i',
        $ua
    );
}

function hc_ml_detect_os(string $ua): string
{
    if (stripos($ua, 'Android') !== false) return 'android';
    if (preg_match('/iPhone|iPad|iPod/i', $ua)) return 'ios';
    if (preg_match('/Windows|Macintosh|Linux|CrOS/i', $ua)) return 'desktop';
    return 'other';
}

function hc_ml_normalize_slug(string $raw): string
{
    $slug = strtolower(trim($raw));
    $slug = preg_replace('/[^a-z0-9_-]/', '', $slug) ?? '';
    return substr($slug, 0, 50);
}

$action = strtolower(trim((string)($_GET['action'] ?? '')));

// 1. Admin Stats API
if ($action === 'stats') {
    if (!hc_ml_is_admin($config)) {
        hc_ml_json(['success' => false, 'error' => 'Unauthorized'], 401);
    }
    $pdo = hc_ml_pdo($config);
    $rows = $pdo->query("
        SELECT ml.id, ml.slug, ml.label, ml.owner_name, ml.target_app,
               ml.click_count, ml.unique_click_count, ml.bot_click_count, ml.install_count,
               ml.utm_source, ml.utm_medium, ml.utm_campaign, ml.is_active,
               ml.last_clicked_at, ml.created_at,
               (SELECT COUNT(*) FROM marketing_link_clicks c
                 WHERE c.link_id = ml.id AND c.is_bot = 0 AND c.click_date = CURDATE()) AS today_clicks
        FROM marketing_links ml
        ORDER BY ml.click_count DESC, ml.id DESC
    ")->fetchAll(PDO::FETCH_ASSOC);
    foreach ($rows as &$r) {
        $r['short_url'] = 'https://hingoliconnect.in/r/' . $r['slug'];
        $r['play_url'] = hc_ml_build_play_url($r, $PLAY_PACKAGES);
        $r['click_count'] = (int)$r['click_count'];
        $r['unique_click_count'] = (int)$r['unique_click_count'];
        $r['bot_click_count'] = (int)$r['bot_click_count'];
        $r['install_count'] = (int)$r['install_count'];
        $r['today_clicks'] = (int)$r['today_clicks'];
    }
    unset($r);
    hc_ml_json(['success' => true, 'count' => count($rows), 'links' => $rows]);
}

// 2. Admin Create / Update Link API
if ($action === 'create' && $_SERVER['REQUEST_METHOD'] === 'POST') {
    if (!hc_ml_is_admin($config)) {
        hc_ml_json(['success' => false, 'error' => 'Unauthorized'], 401);
    }
    $body = json_decode((string)file_get_contents('php://input'), true) ?: $_POST;
    $slug = hc_ml_normalize_slug((string)($body['slug'] ?? ''));
    if (!preg_match('/^[a-z0-9][a-z0-9_-]{1,49}$/', $slug)) {
        hc_ml_json(['success' => false, 'error' => 'Invalid slug (use 2-50 chars: a-z, 0-9, -, _)'], 400);
    }
    $target = ($body['target_app'] ?? 'connect') === 'partner' ? 'partner' : 'connect';
    $label = mb_substr(trim((string)($body['label'] ?? $slug)), 0, 160);
    $owner = mb_substr(trim((string)($body['owner_name'] ?? '')), 0, 120) ?: null;
    $utmSource = preg_replace('/[^a-zA-Z0-9_-]/', '', (string)($body['utm_source'] ?? 'hc_marketing')) ?: 'hc_marketing';
    $utmMedium = preg_replace('/[^a-zA-Z0-9_-]/', '', (string)($body['utm_medium'] ?? 'referral')) ?: 'referral';
    $utmCampaign = preg_replace('/[^a-zA-Z0-9_-]/', '', (string)($body['utm_campaign'] ?? $slug)) ?: $slug;

    $pdo = hc_ml_pdo($config);
    $stmt = $pdo->prepare("
        INSERT INTO marketing_links (slug, label, owner_name, target_app, utm_source, utm_medium, utm_campaign)
        VALUES (?, ?, ?, ?, ?, ?, ?)
        ON DUPLICATE KEY UPDATE
            label = VALUES(label),
            owner_name = VALUES(owner_name),
            target_app = VALUES(target_app),
            utm_source = VALUES(utm_source),
            utm_medium = VALUES(utm_medium),
            utm_campaign = VALUES(utm_campaign),
            is_active = 1
    ");
    $stmt->execute([$slug, $label, $owner, $target, $utmSource, $utmMedium, $utmCampaign]);
    $row = $pdo->query("SELECT * FROM marketing_links WHERE slug = " . $pdo->quote($slug))->fetch(PDO::FETCH_ASSOC);
    hc_ml_json([
        'success' => true,
        'short_url' => 'https://hingoliconnect.in/r/' . $slug,
        'play_url' => hc_ml_build_play_url($row, $PLAY_PACKAGES),
        'link' => $row,
    ], 201);
}

// 3. First-open Install Attribution Hook (for Android InstallReferrerClient)
if ($action === 'install' && $_SERVER['REQUEST_METHOD'] === 'POST') {
    $body = json_decode((string)file_get_contents('php://input'), true) ?: $_POST;
    $slug = hc_ml_normalize_slug((string)($body['slug'] ?? $body['utm_campaign'] ?? ''));
    $deviceId = trim((string)($body['device_id'] ?? ''));
    $target = ($body['target_app'] ?? 'connect') === 'partner' ? 'partner' : 'connect';
    if ($slug === '' || strlen($deviceId) < 8) {
        hc_ml_json(['success' => false, 'error' => 'Missing slug or device_id'], 400);
    }
    $salt = (string)($config['jwt_secret'] ?? 'hc_install_salt');
    $deviceHash = hash('sha256', $salt . '|' . $deviceId);
    $pdo = hc_ml_pdo($config);
    $stmt = $pdo->prepare("SELECT id FROM marketing_links WHERE slug = ? LIMIT 1");
    $stmt->execute([$slug]);
    $linkId = (int)$stmt->fetchColumn();
    if ($linkId <= 0) {
        hc_ml_json(['success' => false, 'error' => 'Unknown slug'], 404);
    }
    $ins = $pdo->prepare("INSERT IGNORE INTO marketing_link_installs (link_id, device_hash, target_app) VALUES (?, ?, ?)");
    $ins->execute([$linkId, $deviceHash, $target]);
    $counted = $ins->rowCount() > 0;
    if ($counted) {
        $pdo->prepare("UPDATE marketing_links SET install_count = install_count + 1 WHERE id = ?")->execute([$linkId]);
    }
    hc_ml_json(['success' => true, 'attributed' => $counted, 'slug' => $slug]);
}

// 4. Public Short Link Redirect (/r/<slug>)
$slug = hc_ml_normalize_slug((string)($_GET['code'] ?? ''));
$fallbackPlayUrl = "https://play.google.com/store/apps/details?id=" . $PLAY_PACKAGES['connect'] . "&referrer=" . rawurlencode('utm_source=hc_marketing&utm_medium=referral&utm_campaign=direct');

if (!preg_match('/^[a-z0-9][a-z0-9_-]{1,49}$/', $slug)) {
    header('Cache-Control: no-store');
    header('Location: ' . $fallbackPlayUrl, true, 302);
    exit;
}

try {
    $pdo = hc_ml_pdo($config);
    $stmt = $pdo->prepare("SELECT * FROM marketing_links WHERE slug = ? LIMIT 1");
    $stmt->execute([$slug]);
    $link = $stmt->fetch(PDO::FETCH_ASSOC);

    if (!$link) {
        // Auto-create dynamic slug on first click so marketing team can mint links instantly!
        $target = (str_starts_with($slug, 'partner-') || str_starts_with($slug, 'p-')) ? 'partner' : 'connect';
        $label = ucwords(str_replace(['-', '_'], ' ', $slug));
        $ins = $pdo->prepare("
            INSERT IGNORE INTO marketing_links (slug, label, target_app, utm_source, utm_medium, utm_campaign)
            VALUES (?, ?, ?, 'hc_marketing', 'referral', ?)
        ");
        $ins->execute([$slug, $label, $target, $slug]);
        $stmt->execute([$slug]);
        $link = $stmt->fetch(PDO::FETCH_ASSOC);
    }

    if (!$link || !(int)$link['is_active']) {
        header('Cache-Control: no-store');
        header('Location: ' . $fallbackPlayUrl, true, 302);
        exit;
    }

    $linkId = (int)$link['id'];
    $ua = (string)($_SERVER['HTTP_USER_AGENT'] ?? '');
    $ip = (string)($_SERVER['HTTP_CF_CONNECTING_IP'] ?? $_SERVER['HTTP_X_FORWARDED_FOR'] ?? $_SERVER['REMOTE_ADDR'] ?? '');
    if (str_contains($ip, ',')) {
        $ip = trim(explode(',', $ip)[0]);
    }
    $today = date('Y-m-d');
    $salt = (string)($config['jwt_secret'] ?? 'hc_click_salt');
    $visitorHash = hash('sha256', "{$salt}|{$today}|{$ip}|{$ua}");
    $isBot = hc_ml_detect_bot($ua) ? 1 : 0;
    $deviceOs = hc_ml_detect_os($ua);
    $refHost = parse_url((string)($_SERVER['HTTP_REFERER'] ?? ''), PHP_URL_HOST);
    $refHost = is_string($refHost) ? substr($refHost, 0, 128) : null;

    $isUnique = false;
    if ($isBot === 0) {
        $chk = $pdo->prepare("
            SELECT 1 FROM marketing_link_clicks
            WHERE link_id = ? AND click_date = ? AND visitor_hash = ? AND is_bot = 0
            LIMIT 1
        ");
        $chk->execute([$linkId, $today, $visitorHash]);
        $isUnique = !$chk->fetchColumn();
    }

    $pdo->prepare("
        INSERT INTO marketing_link_clicks (link_id, visitor_hash, click_date, is_bot, device_os, referrer_host)
        VALUES (?, ?, ?, ?, ?, ?)
    ")->execute([$linkId, $visitorHash, $today, $isBot, $deviceOs, $refHost]);

    if ($isBot) {
        $pdo->prepare("UPDATE marketing_links SET bot_click_count = bot_click_count + 1 WHERE id = ?")
            ->execute([$linkId]);
    } elseif ($isUnique) {
        $pdo->prepare("
            UPDATE marketing_links
            SET click_count = click_count + 1, unique_click_count = unique_click_count + 1, last_clicked_at = NOW()
            WHERE id = ?
        ")->execute([$linkId]);
    } else {
        $pdo->prepare("
            UPDATE marketing_links
            SET click_count = click_count + 1, last_clicked_at = NOW()
            WHERE id = ?
        ")->execute([$linkId]);
    }

    $dest = hc_ml_build_play_url($link, $PLAY_PACKAGES);
} catch (Throwable $e) {
    $dest = $fallbackPlayUrl;
}

header('Cache-Control: no-store, no-cache, must-revalidate');
header('Pragma: no-cache');
header('X-Robots-Tag: noindex, nofollow');
header('Location: ' . $dest, true, 302);
exit;
