<?php
/**
 * Hingoli Connect — Public Business / Service Listing Preview Page & OpenGraph Meta
 * Served at: https://hingoliconnect.in/listing/{id}
 */
require_once __DIR__ . '/db_connect.php';

header('Content-Type: text/html; charset=utf-8');
header('X-Content-Type-Options: nosniff');

$id = isset($_GET['id']) && ctype_digit((string)$_GET['id']) ? (int)$_GET['id'] : 0;
if ($id <= 0 && isset($_SERVER['REQUEST_URI'])) {
    if (preg_match('#/listing/(\d+)#', $_SERVER['REQUEST_URI'], $m)) {
        $id = (int)$m[1];
    }
}

$listing = null;
$priceItems = [];
if ($id > 0) {
    try {
        $db = hingoli_get_pdo();
        $stmt = $db->prepare("
            SELECT l.listing_id, l.title, l.description, l.listing_type, l.location, l.city,
                   l.main_image_url, l.avg_rating, l.review_count, l.is_verified, l.view_count,
                   bl.business_phone,
                   c.name AS cat_name, c.name_mr AS cat_name_mr,
                   pp.phone AS partner_phone, u.phone AS owner_phone
            FROM listings l
            LEFT JOIN business_listings bl ON bl.listing_id = l.listing_id
            LEFT JOIN categories c ON c.category_id = l.category_id
            LEFT JOIN (
                SELECT linked_listing_id, MAX(phone) AS phone
                FROM partner_profiles
                WHERE linked_listing_id IS NOT NULL
                GROUP BY linked_listing_id
            ) pp ON pp.linked_listing_id = l.listing_id
            LEFT JOIN users u ON u.user_id = l.user_id
            WHERE l.listing_id = ? AND l.status = 'active'
            LIMIT 1
        ");
        $stmt->execute([$id]);
        $listing = $stmt->fetch(PDO::FETCH_ASSOC) ?: null;

        if ($listing) {
            $pStmt = $db->prepare("
                SELECT item_name, price, discounted_price, price_unit
                FROM listing_price_list
                WHERE listing_id = ? AND is_active = 1
                ORDER BY sort_order ASC, item_id DESC
                LIMIT 8
            ");
            $pStmt->execute([$id]);
            $priceItems = $pStmt->fetchAll(PDO::FETCH_ASSOC) ?: [];
        }
    } catch (Throwable $e) {
        error_log('listing-preview error: ' . $e->getMessage());
    }
}

function h(string $v): string {
    return htmlspecialchars($v, ENT_QUOTES | ENT_HTML5, 'UTF-8');
}

if (!$listing) {
    http_response_code(404);
    ?>
    <!DOCTYPE html>
    <html lang="en">
    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>Listing Not Found — Hingoli Connect</title>
    </head>
    <body style="font-family:system-ui,sans-serif;text-align:center;padding:60px 20px;background:#F8FAFC;color:#1E293B;">
        <h1>Listing not found</h1>
        <p style="color:#64748B;">This business may have been paused or removed.</p>
        <a href="https://play.google.com/store/apps/details?id=com.hingoli.hub"
           style="display:inline-block;margin-top:16px;padding:12px 24px;background:#116DB6;color:#fff;text-decoration:none;border-radius:10px;font-weight:700;">
            Explore Hingoli Connect
        </a>
    </body>
    </html>
    <?php
    exit;
}

$title = trim((string)$listing['title']);
$catName = trim((string)($listing['cat_name_mr'] ?: $listing['cat_name'] ?: 'Local Business'));
$catEn = trim((string)($listing['cat_name'] ?: 'Local Business'));
$area = trim((string)($listing['location'] ?: $listing['city'] ?: 'Hingoli'));
$desc = trim((string)($listing['description'] ?: ''));
$rating = (float)($listing['avg_rating'] ?? 0);
$reviews = (int)($listing['review_count'] ?? 0);
$verified = (int)($listing['is_verified'] ?? 0) === 1;
$image = trim((string)($listing['main_image_url'] ?? ''));
if ($image === '') {
    $image = 'https://hingoliconnect.in/api/v1/og-default.png';
}
$phone = trim((string)($listing['business_phone'] ?: $listing['partner_phone'] ?: $listing['owner_phone'] ?: ''));
$cleanPhone = preg_replace('/\D+/', '', $phone);
if (strlen($cleanPhone) > 10) $cleanPhone = substr($cleanPhone, -10);

$shareUrl = "https://hingoliconnect.in/listing/$id";
$deepLink = "hingoliconnect://listing/$id";
$playStoreUrl = "https://play.google.com/store/apps/details?id=com.hingoli.hub";
$ogTitle = $title . ($rating > 0 ? " ★ " . number_format($rating, 1) : "") . " — Hingoli Connect";
$ogDescParts = [$catEn, $area . ', Hingoli'];
if ($verified) $ogDescParts[] = 'Verified';
if ($desc !== '') $ogDescParts[] = mb_substr(preg_replace('/\s+/', ' ', $desc), 0, 120);
$ogDesc = implode(' • ', $ogDescParts);
?>
<!DOCTYPE html>
<html lang="mr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><?= h($ogTitle) ?></title>
    <meta name="description" content="<?= h($ogDesc) ?>">
    <meta property="og:type" content="business.business">
    <meta property="og:site_name" content="Hingoli Connect">
    <meta property="og:title" content="<?= h($ogTitle) ?>">
    <meta property="og:description" content="<?= h($ogDesc) ?>">
    <meta property="og:image" content="<?= h($image) ?>">
    <meta property="og:url" content="<?= h($shareUrl) ?>">
    <meta name="twitter:card" content="summary_large_image">
    <meta name="twitter:title" content="<?= h($ogTitle) ?>">
    <meta name="twitter:description" content="<?= h($ogDesc) ?>">
    <meta name="twitter:image" content="<?= h($image) ?>">
    <style>
        * { box-sizing: border-box; margin: 0; padding: 0; }
        body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; background: #F1F5F9; color: #0F172A; line-height: 1.5; }
        .wrap { max-width: 520px; margin: 0 auto; padding: 16px 14px 40px; }
        .card { background: #fff; border-radius: 20px; overflow: hidden; box-shadow: 0 10px 30px rgba(15, 23, 42, 0.08); border: 1px solid #E2E8F0; }
        .hero { position: relative; width: 100%; aspect-ratio: 16/10; background: linear-gradient(135deg, #1E1B4B, #312E81); overflow: hidden; }
        .hero img { width: 100%; height: 100%; object-fit: cover; display: block; }
        .hero-overlay { position: absolute; inset: 0; background: linear-gradient(to top, rgba(15, 23, 42, 0.72), transparent 55%); }
        .top-badges { position: absolute; top: 12px; left: 12px; right: 12px; display: flex; justify-content: space-between; align-items: center; gap: 8px; }
        .pill { padding: 5px 11px; border-radius: 999px; font-size: 12px; font-weight: 800; backdrop-filter: blur(8px); }
        .pill-brand { background: rgba(17, 109, 182, 0.92); color: #fff; }
        .pill-rating { background: rgba(255, 255, 255, 0.95); color: #065F46; }
        .body { padding: 18px 18px 20px; }
        .cat { display: inline-block; background: #EEF2FF; color: #312E81; font-size: 12px; font-weight: 700; padding: 4px 10px; border-radius: 8px; margin-bottom: 8px; }
        h1 { font-size: 22px; font-weight: 800; line-height: 1.25; color: #0F172A; margin-bottom: 6px; }
        .verified { display: inline-block; background: #ECFDF5; color: #047857; font-size: 11px; font-weight: 800; padding: 2px 8px; border-radius: 999px; vertical-align: middle; margin-left: 6px; }
        .meta { color: #475569; font-size: 13.5px; margin-bottom: 12px; }
        .desc { color: #334155; font-size: 14px; margin-bottom: 16px; white-space: pre-line; }
        .catalog { border-top: 1px solid #E2E8F0; padding-top: 14px; margin-bottom: 16px; }
        .catalog h2 { font-size: 14px; font-weight: 800; color: #1E1B4B; margin-bottom: 8px; }
        .price-row { display: flex; justify-content: space-between; align-items: center; padding: 7px 0; border-bottom: 1px dashed #E2E8F0; font-size: 13.5px; }
        .price-row:last-child { border-bottom: none; }
        .price-val { font-weight: 800; color: #0F766E; }
        .cta-primary { display: block; width: 100%; text-align: center; background: linear-gradient(135deg, #EA580C, #F97316); color: #fff; text-decoration: none; font-weight: 800; font-size: 15.5px; padding: 14px; border-radius: 14px; margin-bottom: 10px; }
        .cta-row { display: flex; gap: 10px; }
        .cta-sec { flex: 1; text-align: center; text-decoration: none; font-weight: 700; font-size: 14px; padding: 11px; border-radius: 12px; border: 1.5px solid #CBD5E1; color: #0F172A; background: #fff; }
        .cta-wa { border-color: #22C55E; color: #15803D; background: #F0FDF4; }
        .footer { text-align: center; margin-top: 16px; font-size: 12px; color: #64748B; }
        .footer a { color: #116DB6; text-decoration: none; font-weight: 600; }
    </style>
</head>
<body>
    <div class="wrap">
        <div class="card">
            <div class="hero">
                <?php if ($listing['main_image_url']): ?>
                    <img src="<?= h((string)$listing['main_image_url']) ?>" alt="<?= h($title) ?>">
                <?php endif; ?>
                <div class="hero-overlay"></div>
                <div class="top-badges">
                    <span class="pill pill-brand">Hingoli Connect<?= $verified ? ' ✓' : '' ?></span>
                    <?php if ($rating > 0): ?>
                        <span class="pill pill-rating">★ <?= h(number_format($rating, 1)) ?><?= $reviews > 0 ? " ($reviews)" : '' ?></span>
                    <?php endif; ?>
                </div>
            </div>
            <div class="body">
                <span class="cat"><?= h($catName) ?></span>
                <h1><?= h($title) ?><?php if ($verified): ?><span class="verified">✓ Verified</span><?php endif; ?></h1>
                <div class="meta">📍 <?= h($area) ?></div>
                <?php if ($desc !== ''): ?>
                    <div class="desc"><?= h(mb_substr($desc, 0, 420)) ?></div>
                <?php endif; ?>

                <?php if (!empty($priceItems)): ?>
                    <div class="catalog">
                        <h2>दर पत्रक / उत्पादने (Catalog)</h2>
                        <?php foreach ($priceItems as $it):
                            $p = (float)($it['discounted_price'] ?: $it['price']);
                            $unit = str_replace('_', ' ', (string)($it['price_unit'] ?? ''));
                        ?>
                            <div class="price-row">
                                <span><?= h((string)$it['item_name']) ?></span>
                                <span class="price-val">₹<?= h(number_format($p, 0)) ?><?= $unit ? " / " . h($unit) : '' ?></span>
                            </div>
                        <?php endforeach; ?>
                    </div>
                <?php endif; ?>

                <a class="cta-primary" href="<?= h($deepLink) ?>" onclick="setTimeout(function(){ window.location.href='<?= h($playStoreUrl) ?>'; }, 1200);">
                    📲 Open in Hingoli Connect App
                </a>
                <div class="cta-row">
                    <?php if (strlen($cleanPhone) === 10): ?>
                        <a class="cta-sec" href="tel:+91<?= h($cleanPhone) ?>">📞 Call Now</a>
                        <a class="cta-sec cta-wa" href="https://wa.me/91<?= h($cleanPhone) ?>?text=<?= rawurlencode("Hi $title, found you on Hingoli Connect!") ?>">WhatsApp</a>
                    <?php endif; ?>
                    <a class="cta-sec" href="<?= h($playStoreUrl) ?>">Get App</a>
                </div>
            </div>
        </div>
        <div class="footer">
            Shared via <a href="https://hingoliconnect.in">Hingoli Connect</a> &bull; हिंगोलीचे आपले सुपर अ‍ॅप
        </div>
    </div>
</body>
</html>
