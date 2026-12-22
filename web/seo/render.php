<?php
/**
 * Server-Rendered Dynamic SEO Pages for Hingoli Connect (https://hingoliconnect.in)
 * - Fast, mobile-first Marathi + English HTML with JSON-LD schema
 * - Pulls strictly real data from hingoliconnect_v1 (zero thin/doorway spam)
 * - Every App Download CTA routes through the unique SEO tracking link:
 *     https://hingoliconnect.in/r/google-seo
 */
declare(strict_types=1);

const HC_SEO_BASE = 'https://hingoliconnect.in';
const HC_SEO_TRACK_URL = 'https://hingoliconnect.in/r/google-seo';
const HC_SEO_LOGO = 'https://hingoliconnect.in/images/logo.png';

header('Content-Type: text/html; charset=utf-8');
header('X-Content-Type-Options: nosniff');

function e(string|int|float|null $v): string {
    return htmlspecialchars((string)($v ?? ''), ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
}

function hc_slug(string $text, string $fallback = 'item'): string {
    $s = strtolower(trim($text));
    $s = preg_replace('/[^a-z0-9]+/', '-', $s) ?? '';
    $s = trim($s, '-');
    if ($s === '' || strlen($s) < 2) return $fallback;
    return substr($s, 0, 72);
}

function hc_format_inr(float|int|string|null $val): string {
    if ($val === null || $val === '' || !is_numeric($val)) return '';
    $n = (float)$val;
    if ($n <= 0) return '';
    return '₹' . number_format($n, ($n == floor($n)) ? 0 : 2);
}

function hc_db(): PDO {
    static $pdo = null;
    if ($pdo instanceof PDO) return $pdo;
    $cfg = require '/var/www/hingoliconnect/secrets.php';
    $pdo = new PDO(
        "mysql:host={$cfg['db_host']};port={$cfg['db_port']};dbname={$cfg['db_name']};charset=utf8mb4",
        $cfg['db_user'],
        $cfg['db_pass'],
        [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION, PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC]
    );
    return $pdo;
}

function hc_render_shell(array $meta, string $bodyHtml): void {
    $title = e($meta['title'] ?? 'Hingoli Connect — हिंगोली कनेक्ट');
    $desc = e($meta['description'] ?? 'Find trusted businesses, services, jobs, rides, properties & live rates in Hingoli.');
    $canonical = e($meta['canonical'] ?? HC_SEO_BASE . '/');
    $ogImg = e($meta['image'] ?? HC_SEO_LOGO);
    $robots = e($meta['robots'] ?? 'index, follow');
    $jsonLdBlocks = $meta['jsonld'] ?? [];
    $jsonLdHtml = '';
    foreach ($jsonLdBlocks as $obj) {
        $jsonLdHtml .= "<script type=\"application/ld+json\">" . json_encode($obj, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES) . "</script>\n";
    }
    $track = e(HC_SEO_TRACK_URL);
    $cacheHdr = ($meta['status'] ?? 200) === 200 ? 'public, max-age=300, stale-while-revalidate=900' : 'no-store';
    header("Cache-Control: {$cacheHdr}");
    if (($meta['status'] ?? 200) !== 200) {
        http_response_code((int)$meta['status']);
    }

    echo <<<HTML
<!doctype html>
<html lang="mr-IN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>{$title}</title>
<meta name="description" content="{$desc}">
<meta name="robots" content="{$robots}">
<link rel="canonical" href="{$canonical}">
<meta property="og:type" content="website">
<meta property="og:site_name" content="Hingoli Connect">
<meta property="og:title" content="{$title}">
<meta property="og:description" content="{$desc}">
<meta property="og:url" content="{$canonical}">
<meta property="og:image" content="{$ogImg}">
<meta name="twitter:card" content="summary_large_image">
<meta name="twitter:title" content="{$title}">
<meta name="twitter:description" content="{$desc}">
<meta name="twitter:image" content="{$ogImg}">
<link rel="icon" type="image/png" href="/images/logo.png">
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&display=swap" rel="stylesheet">
<link rel="stylesheet" href="/css/hc-shell.css?v=20261222a">
{$jsonLdHtml}<style>
:root{--brand:#0B63B8;--accent:#FACC15;--bg:#F8FAFC;--card:#FFFFFF;--ink:#0F172A;--muted:#475569;--border:#E2E8F0;--green:#16A34A;--blue:#1D4ED8;}
*{box-sizing:border-box}
body{margin:0;font-family:'Inter',system-ui,-apple-system,"Segoe UI",Roboto,sans-serif;background:var(--bg);color:var(--ink);line-height:1.55;padding-bottom:76px}
a{color:inherit;text-decoration:none}
.btn-app{background:var(--accent);color:#0f172a;font-weight:800;font-size:13px;padding:9px 14px;border-radius:999px;white-space:nowrap;display:inline-flex;align-items:center;gap:6px}
.btn-primary{background:var(--brand);color:#fff;font-weight:700;padding:11px 16px;border-radius:12px;display:inline-flex;align-items:center;gap:8px;font-size:14px}
.btn-green{background:var(--green);color:#fff;font-weight:700;padding:11px 16px;border-radius:12px;display:inline-flex;align-items:center;gap:8px;font-size:14px}
.btn-outline{background:#fff;border:1px solid var(--border);color:var(--ink);font-weight:700;padding:10px 14px;border-radius:12px;display:inline-flex;align-items:center;gap:6px;font-size:14px}
.wrap{max-width:1100px;margin:0 auto;padding:18px 16px}
.crumbs{font-size:12.5px;color:var(--muted);margin-bottom:12px;display:flex;flex-wrap:wrap;gap:6px;align-items:center}
.crumbs a{color:var(--blue)}
.hero{background:var(--card);border:1px solid var(--border);border-radius:18px;padding:20px;box-shadow:0 1px 3px rgba(15,23,42,.04);margin-bottom:18px}
.hero h1{margin:0 0 8px;font-size:clamp(22px,4vw,30px);line-height:1.25}
.sub{color:var(--muted);font-size:14.5px;margin:0 0 14px}
.badge{display:inline-block;background:#eff6ff;color:var(--brand);font-size:12px;font-weight:700;padding:4px 10px;border-radius:999px;margin-bottom:10px}
.badge-green{background:#dcfce7;color:#166534}
.badge-amber{background:#fef3c7;color:#92400e}
.actions{display:flex;flex-wrap:wrap;gap:10px;margin-top:14px}
.grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(250px,1fr));gap:14px}
.card{background:var(--card);border:1px solid var(--border);border-radius:14px;overflow:hidden;display:flex;flex-direction:column;transition:transform .12s ease,box-shadow .12s ease}
.card:hover{transform:translateY(-2px);box-shadow:0 6px 18px rgba(15,23,42,.07)}
.card img{width:100%;height:160px;object-fit:cover;background:#e2e8f0}
.card-body{padding:12px 14px;flex:1;display:flex;flex-direction:column;gap:4px}
.card-title{font-weight:700;font-size:15px;color:var(--ink)}
.card-meta{font-size:12.5px;color:var(--muted)}
.price{font-weight:800;font-size:16px;color:var(--brand);margin-top:auto;padding-top:6px}
.gallery{display:grid;grid-template-columns:repeat(auto-fill,minmax(180px,1fr));gap:10px;margin-top:14px}
.gallery img{width:100%;height:150px;object-fit:cover;border-radius:12px;border:1px solid var(--border);background:#e2e8f0}
.chips{display:flex;flex-wrap:wrap;gap:8px;margin-top:10px}
.chip{background:#fff;border:1px solid var(--border);padding:8px 12px;border-radius:999px;font-size:13px;font-weight:600;color:var(--ink)}
.chip:hover{border-color:var(--brand);background:#eff6ff}
.table{width:100%;border-collapse:collapse;background:#fff;border-radius:14px;overflow:hidden;border:1px solid var(--border)}
.table th,.table td{padding:11px 12px;border-bottom:1px solid var(--border);text-align:left;font-size:14px}
.table th{background:#f1f5f9;font-size:12.5px;text-transform:uppercase;letter-spacing:.03em;color:var(--muted)}
.cta-box{margin-top:22px;background:linear-gradient(135deg,#074A8C,#0B63B8);color:#fff;border-radius:18px;padding:22px;display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:14px}
.cta-box h2{margin:0 0 4px;font-size:19px}
.cta-box p{margin:0;color:#dbeafe;font-size:13.5px}
.sticky-cta{position:fixed;left:0;right:0;bottom:0;z-index:900;background:#fff;border-top:1px solid var(--border);padding:10px 14px;display:flex;align-items:center;justify-content:space-between;gap:10px;box-shadow:0 -4px 16px rgba(15,23,42,.08)}
.sticky-cta div{font-size:12.5px;color:var(--muted)}
.sticky-cta strong{display:block;color:var(--ink);font-size:14px}
.hero-cover{width:100%;max-height:320px;object-fit:cover;border-radius:14px;margin-bottom:14px;background:#e2e8f0}
h2.sec{font-size:18px;margin:22px 0 10px}
@media(min-width:981px){body{padding-bottom:0}.sticky-cta{display:none}}
</style>
</head>
<body>
<header class="hcs-header">
  <div class="hcs-header-inner">
    <a href="/" class="hcs-brand">
      <img src="/images/logo.png" alt="Hingoli Connect">
      <div class="hcs-brand-text">
        <strong>Hingoli Connect</strong>
        <span>हिंगोली कनेक्ट • Super App</span>
      </div>
    </a>
    <nav class="hcs-nav" aria-label="Main Navigation">
      <a href="/">Home</a>
      <a href="/explore">Directory</a>
      <a href="/hingoli-auto-bike-cab-booking">Auto &amp; Cab</a>
      <a href="/hingoli-live-rates">Live Rates</a>
      <a href="/hingoli-xerox-print-delivery">Xerox &amp; Print</a>
      <a href="/about.html">About</a>
      <a href="/contact.html">Contact</a>
    </nav>
    <div class="hcs-actions">
      <a class="hcs-btn-app" href="{$track}" rel="nofollow sponsored">Get App</a>
      <button type="button" class="hcs-burger" data-hcs-open aria-label="Open menu">☰</button>
    </div>
  </div>
</header>
<main class="wrap">
{$bodyHtml}
<section class="cta-box">
  <div>
    <h2>हिंगोली कनेक्ट अ‍ॅप डाउनलोड करा</h2>
    <p>बाईक, ऑटो, कॅब बुकिंग, ३८७+ स्थानिक दुकाने, सेवा, नोकऱ्या, प्रॉपर्टी, झेरॉक्स डिलिव्हरी आणि आजचे मंडी भाव — एकाच अ‍ॅपमध्ये!</p>
  </div>
  <a class="btn-app" href="{$track}" rel="nofollow sponsored">Download Free on Play Store →</a>
</section>
</main>
<footer class="hcs-footer">
  <div class="hcs-footer-inner">
    <div class="hcs-footer-brand">
      <a href="/" class="hcs-brand">
        <img src="/images/logo.png" alt="Hingoli Connect">
        <div class="hcs-brand-text">
          <strong>Hingoli Connect</strong>
          <span>हिंगोली कनेक्ट • Hingoli, MH</span>
        </div>
      </a>
      <p>Hingoli's local super app for verified businesses, home services, bike/auto/cab rides, bazaar shopping, jobs, real estate, xerox delivery &amp; daily mandi rates.</p>
      <a href="{$track}" class="hcs-btn-app" rel="nofollow sponsored">Download on Play Store →</a>
    </div>
    <div>
      <h4>Explore Hingoli</h4>
      <ul>
        <li><a href="/explore">All Categories &amp; Directory</a></li>
        <li><a href="/hingoli-auto-bike-cab-booking">Auto, Bike &amp; Cab Fares</a></li>
        <li><a href="/hingoli-live-rates">Today Mandi &amp; Gold Rates</a></li>
        <li><a href="/hingoli-xerox-print-delivery">Xerox &amp; Print Delivery</a></li>
      </ul>
    </div>
    <div>
      <h4>Company</h4>
      <ul>
        <li><a href="/">Home</a></li>
        <li><a href="/about.html">About Us</a></li>
        <li><a href="/contact.html">Contact Support</a></li>
        <li><a href="/sitemap.xml">Sitemap</a></li>
      </ul>
    </div>
    <div>
      <h4>Legal &amp; Help</h4>
      <ul>
        <li><a href="/privacy-policy">Privacy Policy</a></li>
        <li><a href="/terms-of-service">Terms of Service</a></li>
        <li><a href="/refund-policy">Refund Policy</a></li>
        <li><a href="/shipping-policy.html">Shipping Policy</a></li>
        <li><a href="/delete-account">Account Deletion</a></li>
      </ul>
    </div>
  </div>
  <div class="hcs-footer-bottom">
    <span>© 2026 Hingoli Connect (hingoliconnect.in). All rights reserved.</span>
    <span>Hingoli, Maharashtra 431513 • support@hingoliconnect.in</span>
  </div>
</footer>
<div class="sticky-cta">
  <div><strong>Hingoli Connect App</strong>हिंगोलीतील सर्व सेवा व दुकाने</div>
  <a class="btn-app" href="{$track}" rel="nofollow sponsored">Open in App</a>
</div>
<script src="/js/hc-nav.js?v=20261222a" defer></script>
</body>
</html>
HTML;
}

function hc_404(string $msg = 'Page not found'): void {
    hc_render_shell([
        'status' => 404,
        'robots' => 'noindex, follow',
        'title' => 'Page Not Found | Hingoli Connect',
        'description' => $msg,
        'canonical' => HC_SEO_BASE . '/explore',
    ], '<div class="hero"><h1>404 — ' . e($msg) . '</h1><p class="sub">हिंगोलीतील सर्व दुकाने, सेवा व श्रेणी पाहण्यासाठी खालील बटण दाबा.</p><a class="btn-primary" href="/explore">Browse Hingoli Directory →</a></div>');
}

function hc_render_directory(PDO $pdo): void {
    $cats = $pdo->query("
        SELECT c.category_id, c.name, c.name_mr, c.slug, c.listing_type, COUNT(l.listing_id) AS cnt
        FROM categories c
        JOIN listings l ON l.status = 'active' AND (l.category_id = c.category_id OR l.subcategory_id = c.category_id)
        WHERE c.is_active = 1
        GROUP BY c.category_id, c.name, c.name_mr, c.slug, c.listing_type
        HAVING cnt >= 1
        ORDER BY cnt DESC, c.name ASC
    ")->fetchAll();

    $grouped = ['business' => [], 'services' => [], 'jobs' => []];
    $seen = [];
    foreach ($cats as $c) {
        $slug = hc_slug((string)($c['slug'] ?: $c['name']), 'cat-' . $c['category_id']);
        if (isset($seen[$slug])) continue;
        $seen[$slug] = true;
        $c['_slug'] = $slug;
        $lt = in_array($c['listing_type'], ['business', 'services', 'jobs'], true) ? $c['listing_type'] : 'business';
        $grouped[$lt][] = $c;
    }

    $html = '<div class="crumbs"><a href="/">Home</a> › <span>Hingoli Directory</span></div>';
    $html .= '<div class="hero"><span class="badge">Hingoli Local Directory • हिंगोली डिरेक्टरी</span>';
    $html .= '<h1>Hingoli Businesses, Services, Jobs &amp; Live Rates</h1>';
    $html .= '<p class="sub">हिंगोली शहरातील सर्व दुकाने, डॉक्टर्स, इलेक्ट्रिशियन, प्लंबर, नोकऱ्या, प्रॉपर्टी, मंडी भाव आणि ऑटो/बाईक/कॅब सेवा एकाच ठिकाणी.</p>';
    $html .= '<div class="actions">';
    $html .= '<a class="btn-primary" href="/hingoli-live-rates">Today Mandi &amp; Gold Rates</a>';
    $html .= '<a class="btn-outline" href="/hingoli-auto-bike-cab-booking">Auto / Bike / Cab Fares</a>';
    $html .= '<a class="btn-outline" href="/hingoli-xerox-print-delivery">Xerox &amp; Print Order</a>';
    $html .= '</div></div>';

    $labels = [
        'business' => 'Businesses &amp; Shops in Hingoli (हिंगोलीतील दुकाने व व्यवसाय)',
        'services' => 'Home &amp; Repair Services in Hingoli (हिंगोलीतील सेवा तज्ञ)',
        'jobs' => 'Jobs in Hingoli (हिंगोलीतील नोकऱ्या)',
    ];
    foreach ($labels as $key => $heading) {
        if (empty($grouped[$key])) continue;
        $html .= "<h2 class=\"sec\">{$heading}</h2><div class=\"chips\">";
        foreach ($grouped[$key] as $c) {
            $mr = trim((string)($c['name_mr'] ?? ''));
            $lbl = e($c['name']) . ($mr !== '' && strcasecmp($mr, (string)$c['name']) !== 0 ? ' • ' . e($mr) : '') . ' (' . (int)$c['cnt'] . ')';
            $html .= '<a class="chip" href="/hingoli/' . e($c['_slug']) . '">' . $lbl . '</a>';
        }
        $html .= '</div>';
    }

    hc_render_shell([
        'title' => 'Hingoli Directory — Businesses, Services, Jobs & Live Rates | Hingoli Connect',
        'description' => 'Browse verified businesses, shops, doctors, home services, jobs, real estate & live mandi rates in Hingoli, Maharashtra.',
        'canonical' => HC_SEO_BASE . '/explore',
        'jsonld' => [[
            '@context' => 'https://schema.org',
            '@type' => 'BreadcrumbList',
            'itemListElement' => [
                ['@type' => 'ListItem', 'position' => 1, 'name' => 'Home', 'item' => HC_SEO_BASE . '/'],
                ['@type' => 'ListItem', 'position' => 2, 'name' => 'Hingoli Directory', 'item' => HC_SEO_BASE . '/explore'],
            ],
        ]],
    ], $html);
}

function hc_render_category_hub(PDO $pdo, string $rawSlug): void {
    $slug = hc_slug($rawSlug, '');
    if ($slug === '') { hc_404('Category not found'); return; }

    $allCats = $pdo->query("SELECT category_id, name, name_mr, slug, listing_type, description FROM categories WHERE is_active = 1")->fetchAll();
    $cat = null;
    foreach ($allCats as $c) {
        if (hc_slug((string)($c['slug'] ?: $c['name']), 'cat-' . $c['category_id']) === $slug) {
            $cat = $c;
            break;
        }
    }
    if (!$cat) { hc_404('Category not found in Hingoli'); return; }

    $cid = (int)$cat['category_id'];
    $stmt = $pdo->prepare("
        SELECT l.listing_id, l.listing_type, l.title, l.location, l.city, l.main_image_url, l.avg_rating, l.review_count,
               bl.business_phone, sl.price_min, sl.price_max, jl.salary_min, jl.salary_max
        FROM listings l
        LEFT JOIN business_listings bl ON bl.listing_id = l.listing_id
        LEFT JOIN services_listings sl ON sl.listing_id = l.listing_id
        LEFT JOIN job_listings jl ON jl.listing_id = l.listing_id
        WHERE l.status = 'active' AND (l.category_id = ? OR l.subcategory_id = ?)
        ORDER BY l.is_featured DESC, l.avg_rating DESC, l.listing_id DESC
        LIMIT 80
    ");
    $stmt->execute([$cid, $cid]);
    $items = $stmt->fetchAll();
    if (empty($items)) { hc_404('No active listings in this category yet'); return; }

    $nameEn = (string)$cat['name'];
    $nameMr = trim((string)($cat['name_mr'] ?? ''));
    $titleMrPart = ($nameMr !== '' && strcasecmp($nameMr, $nameEn) !== 0) ? " ({$nameMr})" : '';
    $cnt = count($items);

    $itemList = [];
    $cardsHtml = '<div class="grid">';
    foreach ($items as $i => $it) {
        $prefix = match ($it['listing_type']) { 'services' => 'service', 'jobs' => 'job', default => 'business' };
        $url = "/{$prefix}/" . hc_slug((string)$it['title'], $prefix) . '-' . (int)$it['listing_id'];
        $img = !empty($it['main_image_url']) ? e($it['main_image_url']) : e(HC_SEO_LOGO);
        $loc = trim((string)($it['location'] ?: $it['city'] ?: 'Hingoli'));
        $metaLine = e($loc);
        if ((float)$it['avg_rating'] > 0) $metaLine .= ' • ★ ' . number_format((float)$it['avg_rating'], 1);
        $priceTxt = '';
        if ($it['listing_type'] === 'jobs' && (float)($it['salary_min'] ?? 0) > 0) {
            $priceTxt = hc_format_inr($it['salary_min']) . ((float)($it['salary_max'] ?? 0) > 0 ? ' - ' . hc_format_inr($it['salary_max']) : '');
        } elseif ((float)($it['price_min'] ?? 0) > 0) {
            $priceTxt = hc_format_inr($it['price_min']) . ' onwards';
        }
        $cardsHtml .= '<a class="card" href="' . e($url) . '">'
            . '<img src="' . $img . '" alt="' . e($it['title']) . ' in Hingoli" loading="lazy">'
            . '<div class="card-body">'
            . '<div class="card-title">' . e($it['title']) . '</div>'
            . '<div class="card-meta">' . $metaLine . '</div>'
            . ($priceTxt !== '' ? '<div class="price">' . e($priceTxt) . '</div>' : '')
            . '</div></a>';
        if ($i < 20) {
            $itemList[] = ['@type' => 'ListItem', 'position' => $i + 1, 'name' => (string)$it['title'], 'url' => HC_SEO_BASE . $url];
        }
    }
    $cardsHtml .= '</div>';

    $html = '<div class="crumbs"><a href="/">Home</a> › <a href="/explore">Directory</a> › <span>' . e($nameEn) . '</span></div>';
    $html .= '<div class="hero"><span class="badge badge-amber">' . $cnt . ' Verified Listings in Hingoli</span>';
    $html .= '<h1>Best ' . e($nameEn) . ' in Hingoli' . e($titleMrPart) . '</h1>';
    $html .= '<p class="sub">हिंगोलीमधील ' . $cnt . ' सर्वोत्तम ' . e($nameMr ?: $nameEn) . ' — पत्ता, संपर्क नंबर, फोटो आणि रेटिंग पहा. Hingoli Connect अ‍ॅपवरून थेट कॉल किंवा चॅट करा.</p>';
    $html .= '<div class="actions"><a class="btn-app" href="' . e(HC_SEO_TRACK_URL) . '" rel="nofollow sponsored">Open in Hingoli Connect App →</a><a class="btn-outline" href="/explore">All Categories</a></div></div>';
    $html .= $cardsHtml;

    hc_render_shell([
        'title' => "Best {$nameEn} in Hingoli ({$cnt} Verified) | Hingoli Connect",
        'description' => "Find top {$cnt} {$nameEn}" . ($nameMr ? " ({$nameMr})" : '') . " in Hingoli, Maharashtra. Check phone numbers, addresses, photos & reviews on Hingoli Connect.",
        'canonical' => HC_SEO_BASE . "/hingoli/{$slug}",
        'jsonld' => [
            ['@context' => 'https://schema.org', '@type' => 'BreadcrumbList', 'itemListElement' => [
                ['@type' => 'ListItem', 'position' => 1, 'name' => 'Home', 'item' => HC_SEO_BASE . '/'],
                ['@type' => 'ListItem', 'position' => 2, 'name' => 'Directory', 'item' => HC_SEO_BASE . '/explore'],
                ['@type' => 'ListItem', 'position' => 3, 'name' => "{$nameEn} in Hingoli", 'item' => HC_SEO_BASE . "/hingoli/{$slug}"],
            ]],
            ['@context' => 'https://schema.org', '@type' => 'ItemList', 'name' => "Best {$nameEn} in Hingoli", 'itemListElement' => $itemList],
        ],
    ], $html);
}

function hc_render_listing(PDO $pdo, string $expectedPrefix, int $id): void {
    $stmt = $pdo->prepare("
        SELECT l.*, c.name AS cat_name, c.name_mr AS cat_name_mr, c.slug AS cat_slug,
               sc.name AS subcat_name, sc.name_mr AS subcat_name_mr, sc.slug AS subcat_slug,
               bl.business_phone, bl.business_email, bl.website_url,
               sl.experience_years, sl.availability, sl.price_min AS svc_pmin, sl.price_max AS svc_pmax,
               jl.employment_type, jl.salary_min, jl.salary_max, jl.salary_period, jl.education_required, jl.vacancies,
               u.phone AS owner_phone
        FROM listings l
        LEFT JOIN categories c ON c.category_id = l.category_id
        LEFT JOIN categories sc ON sc.category_id = l.subcategory_id
        LEFT JOIN business_listings bl ON bl.listing_id = l.listing_id
        LEFT JOIN services_listings sl ON sl.listing_id = l.listing_id
        LEFT JOIN job_listings jl ON jl.listing_id = l.listing_id
        LEFT JOIN users u ON u.user_id = l.user_id
        WHERE l.listing_id = ? AND l.status = 'active'
        LIMIT 1
    ");
    $stmt->execute([$id]);
    $row = $stmt->fetch();
    if (!$row) { hc_404('Listing not found'); return; }

    $prefix = match ($row['listing_type']) { 'services' => 'service', 'jobs' => 'job', default => 'business' };
    $slug = hc_slug((string)$row['title'], $prefix);
    $canonical = HC_SEO_BASE . "/{$prefix}/{$slug}-{$id}";

    $imgsStmt = $pdo->prepare("SELECT image_url, alt_text FROM listing_images WHERE listing_id = ? ORDER BY sort_order, image_id LIMIT 12");
    $imgsStmt->execute([$id]);
    $gallery = $imgsStmt->fetchAll();

    $phone = trim((string)($row['business_phone'] ?: $row['owner_phone'] ?: ''));
    $digits = preg_replace('/\D+/', '', $phone) ?? '';
    $last10 = strlen($digits) >= 10 ? substr($digits, -10) : '';
    $catName = (string)($row['subcat_name'] ?: $row['cat_name'] ?: 'Local Business');
    $catSlug = hc_slug((string)($row['subcat_slug'] ?: $row['cat_slug'] ?: $catName), '');
    $loc = trim((string)($row['location'] ?: $row['city'] ?: 'Hingoli, Maharashtra'));
    $cover = !empty($row['main_image_url']) ? (string)$row['main_image_url'] : (!empty($gallery[0]['image_url']) ? (string)$gallery[0]['image_url'] : HC_SEO_LOGO);

    $html = '<div class="crumbs"><a href="/">Home</a> › <a href="/explore">Directory</a>';
    if ($catSlug !== '') $html .= ' › <a href="/hingoli/' . e($catSlug) . '">' . e($catName) . '</a>';
    $html .= ' › <span>' . e($row['title']) . '</span></div>';

    $html .= '<div class="hero">';
    if (!empty($row['main_image_url'])) {
        $html .= '<img class="hero-cover" src="' . e($cover) . '" alt="' . e($row['title']) . ' — Hingoli">';
    }
    $html .= '<span class="badge">' . e($catName) . ($row['is_verified'] ? ' • Verified' : '') . '</span>';
    $html .= '<h1>' . e($row['title']) . ' — ' . e($row['city'] ?: 'Hingoli') . '</h1>';
    $metaBits = [e($loc)];
    if ((float)$row['avg_rating'] > 0) $metaBits[] = '★ ' . number_format((float)$row['avg_rating'], 1) . ' (' . (int)$row['review_count'] . ' reviews)';
    if ($row['listing_type'] === 'jobs' && (float)($row['salary_min'] ?? 0) > 0) {
        $metaBits[] = 'Salary: ' . hc_format_inr($row['salary_min']) . ((float)($row['salary_max'] ?? 0) > 0 ? ' – ' . hc_format_inr($row['salary_max']) : '');
    }
    $html .= '<p class="sub">' . implode(' • ', $metaBits) . '</p>';
    if (!empty($row['description'])) {
        $html .= '<p style="margin:10px 0 0;color:#1e293b;white-space:pre-line">' . e($row['description']) . '</p>';
    }

    $html .= '<div class="actions">';
    if ($last10 !== '') {
        $html .= '<a class="btn-green" href="tel:+91' . e($last10) . '">Call Now</a>';
    }
    if (!empty($row['latitude']) && !empty($row['longitude'])) {
        $html .= '<a class="btn-outline" target="_blank" rel="noopener" href="https://www.google.com/maps/search/?api=1&query=' . e($row['latitude'] . ',' . $row['longitude']) . '">Directions</a>';
    }
    $html .= '<a class="btn-app" href="' . e(HC_SEO_TRACK_URL) . '" rel="nofollow sponsored">Chat / Book in App →</a>';
    $html .= '</div>';

    if (count($gallery) > 0) {
        $html .= '<h2 class="sec">Photos</h2><div class="gallery">';
        foreach ($gallery as $g) {
            if (empty($g['image_url'])) continue;
            $html .= '<img src="' . e($g['image_url']) . '" alt="' . e($g['alt_text'] ?: $row['title']) . '" loading="lazy">';
        }
        $html .= '</div>';
    }
    $html .= '</div>';

    // Related listings in same category
    $relCat = (int)($row['subcategory_id'] ?: $row['category_id'] ?: 0);
    if ($relCat > 0) {
        $rs = $pdo->prepare("SELECT listing_id, listing_type, title, location, main_image_url FROM listings WHERE status='active' AND listing_id != ? AND (category_id = ? OR subcategory_id = ?) ORDER BY is_featured DESC, listing_id DESC LIMIT 6");
        $rs->execute([$id, $relCat, $relCat]);
        $rels = $rs->fetchAll();
        if (!empty($rels)) {
            $html .= '<h2 class="sec">More ' . e($catName) . ' in Hingoli</h2><div class="grid">';
            foreach ($rels as $rl) {
                $rp = match ($rl['listing_type']) { 'services' => 'service', 'jobs' => 'job', default => 'business' };
                $rUrl = "/{$rp}/" . hc_slug((string)$rl['title'], $rp) . '-' . (int)$rl['listing_id'];
                $html .= '<a class="card" href="' . e($rUrl) . '">'
                    . '<img src="' . e($rl['main_image_url'] ?: HC_SEO_LOGO) . '" alt="' . e($rl['title']) . '" loading="lazy">'
                    . '<div class="card-body"><div class="card-title">' . e($rl['title']) . '</div>'
                    . '<div class="card-meta">' . e($rl['location'] ?: 'Hingoli') . '</div></div></a>';
            }
            $html .= '</div>';
        }
    }

    $ld = ($row['listing_type'] === 'jobs') ? [
        '@context' => 'https://schema.org',
        '@type' => 'JobPosting',
        'title' => (string)$row['title'],
        'description' => strip_tags((string)($row['description'] ?: $row['title'])),
        'datePosted' => substr((string)($row['created_at'] ?: gmdate('Y-m-d')), 0, 10),
        'employmentType' => strtoupper((string)($row['employment_type'] ?: 'FULL_TIME')),
        'hiringOrganization' => ['@type' => 'Organization', 'name' => 'Hingoli Connect Partner', 'sameAs' => HC_SEO_BASE],
        'jobLocation' => ['@type' => 'Place', 'address' => ['@type' => 'PostalAddress', 'addressLocality' => (string)($row['city'] ?: 'Hingoli'), 'addressRegion' => 'MH', 'addressCountry' => 'IN']],
    ] : [
        '@context' => 'https://schema.org',
        '@type' => 'LocalBusiness',
        'name' => (string)$row['title'],
        'image' => $cover,
        'url' => $canonical,
        'address' => ['@type' => 'PostalAddress', 'streetAddress' => $loc, 'addressLocality' => (string)($row['city'] ?: 'Hingoli'), 'addressRegion' => 'Maharashtra', 'addressCountry' => 'IN'],
    ];
    if ($last10 !== '' && $row['listing_type'] !== 'jobs') {
        $ld['telephone'] = '+91' . $last10;
    }
    if ((float)$row['avg_rating'] > 0 && (int)$row['review_count'] > 0 && $row['listing_type'] !== 'jobs') {
        $ld['aggregateRating'] = ['@type' => 'AggregateRating', 'ratingValue' => round((float)$row['avg_rating'], 1), 'reviewCount' => (int)$row['review_count']];
    }

    hc_render_shell([
        'title' => "{$row['title']} — {$catName} in Hingoli | Hingoli Connect",
        'description' => mb_substr(trim(strip_tags((string)($row['description'] ?: "{$row['title']} — {$catName} in {$loc}. Call, get directions & book via Hingoli Connect."))), 0, 155),
        'canonical' => $canonical,
        'image' => $cover,
        'jsonld' => [$ld],
    ], $html);
}

function hc_render_product(PDO $pdo, int $id): void {
    $st = $pdo->prepare("SELECT * FROM shop_products WHERE product_id = ? AND is_active = 1 LIMIT 1");
    $st->execute([$id]);
    $p = $st->fetch();
    if (!$p) { hc_404('Product not found'); return; }
    $slug = hc_slug((string)$p['product_name'], 'product');
    $price = (float)($p['discounted_price'] > 0 ? $p['discounted_price'] : $p['price']);
    $img = (string)($p['image_url'] ?: HC_SEO_LOGO);
    $html = '<div class="crumbs"><a href="/">Home</a> › <a href="/explore">Directory</a> › <span>Bazaar Product</span></div>';
    $html .= '<div class="hero">';
    if (!empty($p['image_url'])) $html .= '<img class="hero-cover" src="' . e($img) . '" alt="' . e($p['product_name']) . '">';
    $html .= '<span class="badge badge-amber">Hingoli Bazaar • Home Delivery</span>';
    $html .= '<h1>' . e($p['product_name']) . ' in Hingoli</h1>';
    if ($price > 0) $html .= '<div class="price" style="font-size:24px;margin:8px 0">' . e(hc_format_inr($price)) . '</div>';
    if (!empty($p['description'])) $html .= '<p class="sub">' . e($p['description']) . '</p>';
    $html .= '<div class="actions"><a class="btn-app" href="' . e(HC_SEO_TRACK_URL) . '" rel="nofollow sponsored">Buy on Hingoli Connect App →</a></div></div>';
    hc_render_shell([
        'title' => "{$p['product_name']} Price in Hingoli | Hingoli Connect Bazaar",
        'description' => "Buy {$p['product_name']} in Hingoli" . ($price > 0 ? " at " . hc_format_inr($price) : '') . " with local delivery on Hingoli Connect.",
        'canonical' => HC_SEO_BASE . "/product/{$slug}-{$id}",
        'image' => $img,
        'jsonld' => [['@context' => 'https://schema.org', '@type' => 'Product', 'name' => (string)$p['product_name'], 'image' => $img, 'offers' => ['@type' => 'Offer', 'priceCurrency' => 'INR', 'price' => $price, 'availability' => 'https://schema.org/InStock']]],
    ], $html);
}

function hc_render_used(PDO $pdo, int $id): void {
    $st = $pdo->prepare("SELECT * FROM old_products WHERE product_id = ? AND status = 'active' LIMIT 1");
    $st->execute([$id]);
    $o = $st->fetch();
    if (!$o) { hc_404('Item not found'); return; }
    $slug = hc_slug((string)$o['product_name'], 'used');
    $price = (float)($o['price'] ?? 0);
    $img = (string)($o['image_url'] ?: HC_SEO_LOGO);
    $html = '<div class="crumbs"><a href="/">Home</a> › <a href="/explore">Directory</a> › <span>Used Item</span></div>';
    $html .= '<div class="hero">';
    if (!empty($o['image_url'])) $html .= '<img class="hero-cover" src="' . e($img) . '" alt="' . e($o['product_name']) . '">';
    $html .= '<span class="badge badge-green">Second-Hand in ' . e($o['city'] ?: 'Hingoli') . '</span>';
    $html .= '<h1>' . e($o['product_name']) . ' — Used Sale in Hingoli</h1>';
    if ($price > 0) $html .= '<div class="price" style="font-size:24px;margin:8px 0">' . e(hc_format_inr($price)) . '</div>';
    if (!empty($o['description'])) $html .= '<p class="sub">' . e($o['description']) . '</p>';
    $html .= '<div class="actions"><a class="btn-app" href="' . e(HC_SEO_TRACK_URL) . '" rel="nofollow sponsored">Contact Seller in App →</a></div></div>';
    hc_render_shell([
        'title' => "Used {$o['product_name']} for Sale in Hingoli | Hingoli Connect",
        'description' => "Buy second-hand {$o['product_name']} in Hingoli" . ($price > 0 ? " for " . hc_format_inr($price) : '') . ". Chat directly with local seller on Hingoli Connect.",
        'canonical' => HC_SEO_BASE . "/used/{$slug}-{$id}",
        'image' => $img,
        'jsonld' => [['@context' => 'https://schema.org', '@type' => 'Product', 'name' => (string)$o['product_name'], 'image' => $img, 'itemCondition' => 'https://schema.org/UsedCondition', 'offers' => ['@type' => 'Offer', 'priceCurrency' => 'INR', 'price' => $price]]],
    ], $html);
}

function hc_render_property(PDO $pdo, int $id): void {
    $st = $pdo->prepare("SELECT * FROM real_estate_listings WHERE property_id = ? AND status = 'active' LIMIT 1");
    $st->execute([$id]);
    $r = $st->fetch();
    if (!$r) { hc_404('Property not found'); return; }
    $slug = hc_slug((string)$r['title'], 'property');
    $img = (string)($r['main_image_url'] ?: HC_SEO_LOGO);
    $html = '<div class="crumbs"><a href="/">Home</a> › <a href="/explore">Directory</a> › <span>Real Estate</span></div>';
    $html .= '<div class="hero">';
    if (!empty($r['main_image_url'])) $html .= '<img class="hero-cover" src="' . e($img) . '" alt="' . e($r['title']) . '">';
    $html .= '<span class="badge">' . e(ucfirst((string)$r['property_type']) . ' • ' . ucfirst((string)$r['deal_type'])) . '</span>';
    $html .= '<h1>' . e($r['title']) . ' — ' . e($r['location'] ?: 'Hingoli') . '</h1>';
    if (!empty($r['price_label'])) $html .= '<div class="price" style="font-size:24px;margin:8px 0">' . e($r['price_label']) . '</div>';
    if (!empty($r['area_text'])) $html .= '<p class="sub">Area: ' . e($r['area_text']) . '</p>';
    if (!empty($r['description'])) $html .= '<p style="color:#1e293b">' . e($r['description']) . '</p>';
    $html .= '<div class="actions"><a class="btn-app" href="' . e(HC_SEO_TRACK_URL) . '" rel="nofollow sponsored">View Owner Details in App →</a></div></div>';
    hc_render_shell([
        'title' => "{$r['title']} in {$r['city']} | Hingoli Property",
        'description' => "{$r['title']} — {$r['area_text']} {$r['location']} {$r['price_label']}. Verified real estate in Hingoli on Hingoli Connect.",
        'canonical' => HC_SEO_BASE . "/property/{$slug}-{$id}",
        'image' => $img,
    ], $html);
}

function hc_render_live_rates(PDO $pdo): void {
    $rows = $pdo->query("SELECT rate_group, label_mr, label_en, price_text, unit_mr, unit_en, updated_at FROM city_live_rates WHERE is_active = 1 ORDER BY rate_group, sort_order, id")->fetchAll();
    $html = '<div class="crumbs"><a href="/">Home</a> › <span>Hingoli Live Rates</span></div>';
    $html .= '<div class="hero"><span class="badge badge-green">Updated Daily • हिंगोली आजचे भाव</span>';
    $html .= '<h1>Hingoli Today Mandi Bhav, Gold &amp; Silver Rates (हिंगोली आजचे बाजार भाव)</h1>';
    $html .= '<p class="sub">हिंगोली कृषी उत्पन्न बाजार समिती सोयाबीन, कापूस, तूर, हळद, चणा तसेच २४K/२२K सोने व चांदीचे ताजे भाव.</p></div>';
    $html .= '<table class="table"><thead><tr><th>Commodity / वस्तू</th><th>Price / भाव</th><th>Unit</th></tr></thead><tbody>';
    foreach ($rows as $r) {
        $html .= '<tr><td><strong>' . e($r['label_mr'] ?: $r['label_en']) . '</strong><br><span style="color:#64748b;font-size:12px">' . e($r['label_en']) . '</span></td>'
            . '<td style="font-weight:800;color:#1e1b4b">' . e($r['price_text']) . '</td>'
            . '<td>' . e($r['unit_mr'] ?: $r['unit_en']) . '</td></tr>';
    }
    $html .= '</tbody></table>';
    hc_render_shell([
        'title' => 'Hingoli Today Mandi Bhav, Soyabean, Halad, Gold & Silver Rate | Hingoli Connect',
        'description' => 'Check today Hingoli APMC mandi bhav (soyabean, kapus, tur, halad, chana) and live 24K/22K gold & silver rates updated on Hingoli Connect.',
        'canonical' => HC_SEO_BASE . '/hingoli-live-rates',
    ], $html);
}

function hc_render_rides(PDO $pdo): void {
    $rules = $pdo->query("SELECT vehicle_type, base_fare, base_distance_km, per_km_rate, min_fare, default_passengers FROM ride_fare_rules WHERE is_active = 1 ORDER BY rule_id")->fetchAll();
    $html = '<div class="crumbs"><a href="/">Home</a> › <span>Auto, Bike &amp; Cab Booking</span></div>';
    $html .= '<div class="hero"><span class="badge badge-amber">Live City Rides • हिंगोली प्रवास</span>';
    $html .= '<h1>Book Bike, Auto &amp; Cab in Hingoli (हिंगोली बाईक, ऑटो व कॅब बुकिंग)</h1>';
    $html .= '<p class="sub">हिंगोली शहरात पारदर्शक व परवडणाऱ्या दरात तात्काळ बाईक, ऑटो रिक्षा आणि एसी कॅब बुक करा.</p>';
    $html .= '<div class="actions"><a class="btn-app" href="' . e(HC_SEO_TRACK_URL) . '" rel="nofollow sponsored">Book Ride in Hingoli Connect App →</a></div></div>';
    $html .= '<table class="table"><thead><tr><th>Vehicle</th><th>Base Fare</th><th>Per KM After</th><th>Passengers</th></tr></thead><tbody>';
    foreach ($rules as $r) {
        $html .= '<tr><td style="font-weight:700;text-transform:capitalize">' . e($r['vehicle_type']) . '</td>'
            . '<td>' . e(hc_format_inr($r['base_fare'])) . ' (up to ' . e($r['base_distance_km']) . ' km)</td>'
            . '<td>' . e(hc_format_inr($r['per_km_rate'])) . ' / km</td>'
            . '<td>' . (int)$r['default_passengers'] . '</td></tr>';
    }
    $html .= '</tbody></table>';
    hc_render_shell([
        'title' => 'Hingoli Auto, Bike & Cab Booking — Live Fares | Hingoli Connect',
        'description' => 'Book affordable bike taxi, auto rickshaw & cab rides in Hingoli instantly. Check transparent per-km fares on Hingoli Connect.',
        'canonical' => HC_SEO_BASE . '/hingoli-auto-bike-cab-booking',
    ], $html);
}

function hc_render_print(PDO $pdo): void {
    $rules = $pdo->query("SELECT print_type, title_mr, title_en, bw_rate, color_rate FROM print_rate_rules WHERE is_active = 1 ORDER BY sort_order, rule_id")->fetchAll();
    $html = '<div class="crumbs"><a href="/">Home</a> › <span>Xerox &amp; Print Delivery</span></div>';
    $html .= '<div class="hero"><span class="badge">Home Delivery in Hingoli • घरपोच सेवा</span>';
    $html .= '<h1>Xerox, Photo, Banner &amp; Book Printing in Hingoli (हिंगोली झेरॉक्स व प्रिंट)</h1>';
    $html .= '<p class="sub">PDF, फोटो किंवा डॉक्युमेंट अपलोड करा आणि हिंगोलीत सर्व प्रिंट घरपोच मिळवा.</p>';
    $html .= '<div class="actions"><a class="btn-app" href="' . e(HC_SEO_TRACK_URL) . '" rel="nofollow sponsored">Order Print in App →</a></div></div>';
    $html .= '<table class="table"><thead><tr><th>Print Type</th><th>B&amp;W Rate</th><th>Color Rate</th></tr></thead><tbody>';
    foreach ($rules as $r) {
        $html .= '<tr><td><strong>' . e($r['title_mr'] ?: $r['title_en']) . '</strong><br><span style="color:#64748b;font-size:12px">' . e($r['title_en']) . '</span></td>'
            . '<td>' . e(hc_format_inr($r['bw_rate']) ?: '—') . '</td>'
            . '<td>' . e(hc_format_inr($r['color_rate']) ?: '—') . '</td></tr>';
    }
    $html .= '</tbody></table>';
    hc_render_shell([
        'title' => 'Xerox, Photo Print, Banner & Visiting Card Delivery in Hingoli | Hingoli Connect',
        'description' => 'Order xerox, book printing, photo prints, flex banners & visiting cards online with home delivery in Hingoli via Hingoli Connect.',
        'canonical' => HC_SEO_BASE . '/hingoli-xerox-print-delivery',
    ], $html);
}

try {
    $pdo = hc_db();
    $route = (string)($_GET['route'] ?? '');
    $id = isset($_GET['id']) ? (int)$_GET['id'] : 0;
    $slug = (string)($_GET['slug'] ?? '');

    match ($route) {
        'directory' => hc_render_directory($pdo),
        'hub' => hc_render_category_hub($pdo, $slug),
        'business' => hc_render_listing($pdo, 'business', $id),
        'service' => hc_render_listing($pdo, 'service', $id),
        'job' => hc_render_listing($pdo, 'job', $id),
        'product' => hc_render_product($pdo, $id),
        'used' => hc_render_used($pdo, $id),
        'property' => hc_render_property($pdo, $id),
        'rates' => hc_render_live_rates($pdo),
        'rides' => hc_render_rides($pdo),
        'print' => hc_render_print($pdo),
        default => hc_404('Page not found'),
    };
} catch (Throwable $ex) {
    error_log('HC SEO error: ' . $ex->getMessage());
    hc_404('Temporary error loading page');
}
