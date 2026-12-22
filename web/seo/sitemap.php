<?php
/**
 * Dynamic XML Sitemap for Hingoli Connect (https://hingoliconnect.in/sitemap.xml)
 * Generates Google-safe URLs backed strictly by REAL active records in hingoliconnect_v1.
 */
declare(strict_types=1);

header('Content-Type: application/xml; charset=utf-8');
header('Cache-Control: public, max-age=600, stale-while-revalidate=1800');

$cacheKey = 'hc_seo_sitemap_xml_v2';
if (function_exists('apcu_fetch')) {
    $ok = false;
    $cached = apcu_fetch($cacheKey, $ok);
    if ($ok && is_string($cached) && $cached !== '') {
        echo $cached;
        exit;
    }
}

$cfg = require '/var/www/hingoliconnect/secrets.php';
$pdo = new PDO(
    "mysql:host={$cfg['db_host']};port={$cfg['db_port']};dbname={$cfg['db_name']};charset=utf8mb4",
    $cfg['db_user'],
    $cfg['db_pass'],
    [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION, PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC]
);

function hc_seo_slug(string $text, string $fallback = 'item'): string {
    $s = strtolower(trim($text));
    $s = preg_replace('/[^a-z0-9]+/', '-', $s) ?? '';
    $s = trim($s, '-');
    if ($s === '' || strlen($s) < 2) return $fallback;
    return substr($s, 0, 72);
}

function hc_seo_city_slug(string $title, ?string $city = 'Hingoli', string $fallback = 'item'): string {
    $base = hc_seo_slug($title, $fallback);
    $citySlug = hc_seo_slug((string)($city ?: 'hingoli'), 'hingoli');
    if ($citySlug === '' || $citySlug === 'item') $citySlug = 'hingoli';
    if (!preg_match('/(?:^|-)' . preg_quote($citySlug, '/') . '(?:-|$)/', $base)) {
        $base = rtrim(substr($base, 0, 62), '-') . '-' . $citySlug;
    }
    return $base;
}

function hc_xml_url(string $loc, string $lastmod, string $changefreq, string $priority): string {
    $locEsc = htmlspecialchars($loc, ENT_XML1 | ENT_QUOTES, 'UTF-8');
    return "  <url>\n"
        . "    <loc>{$locEsc}</loc>\n"
        . "    <lastmod>{$lastmod}</lastmod>\n"
        . "    <changefreq>{$changefreq}</changefreq>\n"
        . "    <priority>{$priority}</priority>\n"
        . "  </url>\n";
}

$today = gmdate('Y-m-d');
$base = 'https://hingoliconnect.in';

$xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n";
$xml .= "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n";

// Core high-intent pages (never include login/cart/checkout/dashboard)
$staticPages = [
    ['/', '1.0', 'daily'],
    ['/explore', '0.9', 'daily'],
    ['/hingoli-live-rates', '0.9', 'hourly'],
    ['/hingoli-auto-bike-cab-booking', '0.9', 'weekly'],
    ['/hingoli-xerox-print-delivery', '0.8', 'weekly'],
    ['/about.html', '0.6', 'monthly'],
    ['/contact.html', '0.6', 'monthly'],
    ['/privacy-policy', '0.3', 'yearly'],
    ['/terms-of-service', '0.3', 'yearly'],
];
foreach ($staticPages as [$path, $prio, $freq]) {
    $xml .= hc_xml_url($base . $path, $today, $freq, $prio);
}

// Populated category & subcategory hubs (real listings only — zero empty doorway pages!)
$catStmt = $pdo->query("
    SELECT c.category_id, c.slug, c.name, MAX(l.updated_at) AS last_upd, COUNT(l.listing_id) AS cnt
    FROM categories c
    JOIN listings l ON l.status = 'active' AND (l.category_id = c.category_id OR l.subcategory_id = c.category_id)
    WHERE c.is_active = 1
    GROUP BY c.category_id, c.slug, c.name
    HAVING cnt >= 1
    ORDER BY cnt DESC, c.category_id ASC
");
$seenCatSlugs = [];
foreach ($catStmt->fetchAll() as $c) {
    $slug = hc_seo_slug((string)($c['slug'] ?: $c['name']), 'cat-' . $c['category_id']);
    if (isset($seenCatSlugs[$slug])) continue;
    $seenCatSlugs[$slug] = true;
    $lm = !empty($c['last_upd']) ? substr((string)$c['last_upd'], 0, 10) : $today;
    $prio = ((int)$c['cnt'] >= 5) ? '0.85' : '0.75';
    $xml .= hc_xml_url("{$base}/hingoli/{$slug}", $lm, 'weekly', $prio);
}

// Active Business, Service & Job listings
$lStmt = $pdo->query("
    SELECT listing_id, listing_type, title, city, updated_at
    FROM listings
    WHERE status = 'active' AND listing_type IN ('business', 'services', 'jobs')
    ORDER BY is_featured DESC, listing_id DESC
    LIMIT 10000
");
foreach ($lStmt->fetchAll() as $l) {
    $prefix = match ($l['listing_type']) {
        'services' => 'service',
        'jobs' => 'job',
        default => 'business',
    };
    $slug = hc_seo_city_slug((string)$l['title'], $l['city'] ?? 'Hingoli', $prefix);
    $lm = !empty($l['updated_at']) ? substr((string)$l['updated_at'], 0, 10) : $today;
    $xml .= hc_xml_url("{$base}/{$prefix}/{$slug}-{$l['listing_id']}", $lm, 'weekly', '0.7');
}

// Active Bazaar / Shop products
$pStmt = $pdo->query("
    SELECT product_id, product_name, updated_at
    FROM shop_products
    WHERE is_active = 1 AND (verification_status IS NULL OR verification_status != 'rejected')
    ORDER BY product_id DESC
    LIMIT 5000
");
foreach ($pStmt->fetchAll() as $p) {
    $slug = hc_seo_city_slug((string)$p['product_name'], 'Hingoli', 'product');
    $lm = !empty($p['updated_at']) ? substr((string)$p['updated_at'], 0, 10) : $today;
    $xml .= hc_xml_url("{$base}/product/{$slug}-{$p['product_id']}", $lm, 'weekly', '0.6');
}

// Active Used / Old sell items
$oStmt = $pdo->query("
    SELECT product_id, product_name, city, updated_at
    FROM old_products
    WHERE status = 'active'
    ORDER BY product_id DESC
    LIMIT 5000
");
foreach ($oStmt->fetchAll() as $o) {
    $slug = hc_seo_city_slug((string)$o['product_name'], $o['city'] ?? 'Hingoli', 'used');
    $lm = !empty($o['updated_at']) ? substr((string)$o['updated_at'], 0, 10) : $today;
    $xml .= hc_xml_url("{$base}/used/{$slug}-{$o['product_id']}", $lm, 'weekly', '0.6');
}

// Active Real Estate properties
$rStmt = $pdo->query("
    SELECT property_id, title, city, updated_at
    FROM real_estate_listings
    WHERE status = 'active'
    ORDER BY property_id DESC
    LIMIT 2000
");
foreach ($rStmt->fetchAll() as $r) {
    $slug = hc_seo_city_slug((string)$r['title'], $r['city'] ?? 'Hingoli', 'property');
    $lm = !empty($r['updated_at']) ? substr((string)$r['updated_at'], 0, 10) : $today;
    $xml .= hc_xml_url("{$base}/property/{$slug}-{$r['property_id']}", $lm, 'weekly', '0.7');
}

$xml .= "</urlset>\n";

if (function_exists('apcu_store')) {
    apcu_store($cacheKey, $xml, 600);
}
echo $xml;
