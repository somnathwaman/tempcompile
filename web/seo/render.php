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

function hc_city_slug(string $title, ?string $city = 'Hingoli', string $fallback = 'item'): string {
    $base = hc_slug($title, $fallback);
    $citySlug = hc_slug((string)($city ?: 'hingoli'), 'hingoli');
    if ($citySlug === '' || $citySlug === 'item') $citySlug = 'hingoli';
    if (!preg_match('/(?:^|-)' . preg_quote($citySlug, '/') . '(?:-|$)/', $base)) {
        $base = rtrim(substr($base, 0, 62), '-') . '-' . $citySlug;
    }
    return $base;
}

function hc_ensure_canonical_redirect(string $canonicalPath): void {
    $reqPath = parse_url((string)($_SERVER['REQUEST_URI'] ?? ''), PHP_URL_PATH) ?: '';
    if ($reqPath !== '' && rtrim($reqPath, '/') !== rtrim($canonicalPath, '/')) {
        header('Location: ' . HC_SEO_BASE . $canonicalPath, true, 301);
        exit;
    }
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

    $headerPartial = @file_get_contents('/var/www/hingoliconnect/partials/header.html');
    $footerPartial = @file_get_contents('/var/www/hingoliconnect/partials/footer.html');
    if ($headerPartial === false || trim($headerPartial) === '') {
        $headerPartial = '<header class="hcs-header" data-hc-unified="1"><div class="hcs-header-inner"><a href="/" class="hcs-brand"><img src="/images/logo.png" alt="Hingoli Connect"><div class="hcs-brand-text"><strong>Hingoli Connect</strong><span>हिंगोली कनेक्ट • Super App</span></div></a><nav class="hcs-nav" aria-label="Main Navigation"><a href="/">Home</a><a href="/explore">Directory</a><a href="/hingoli-auto-bike-cab-booking">Auto &amp; Cab</a><a href="/hingoli-live-rates">Live Rates</a><a href="/hingoli-xerox-print-delivery">Xerox &amp; Print</a><a href="/about.html">About</a><a href="/contact.html">Contact</a></nav><div class="hcs-actions"><a href="' . $track . '" class="hcs-btn-app" rel="nofollow sponsored">Get App</a><button type="button" class="hcs-burger" data-hcs-open aria-label="Open menu">☰</button></div></div></header>';
    }
    if ($footerPartial === false || trim($footerPartial) === '') {
        $footerPartial = '<footer class="hcs-footer" data-hc-unified="1"><div class="hcs-footer-bottom"><span>© 2026 Hingoli Connect (hingoliconnect.in). All rights reserved.</span></div></footer>';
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
<link rel="stylesheet" href="/css/hc-shell.css?v=20261222b">
<link rel="stylesheet" href="/css/hc-directory.css?v=20261222a">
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
{$headerPartial}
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
{$footerPartial}
<div class="sticky-cta">
  <div><strong>Hingoli Connect App</strong>हिंगोलीतील सर्व सेवा व दुकाने</div>
  <a class="btn-app" href="{$track}" rel="nofollow sponsored">Open in App</a>
</div>
<script src="/js/hc-nav.js?v=20261222b" defer></script>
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

function hc_jd_svg(string $name): string {
    return match ($name) {
        'hospital' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 6v12M6 12h12"/><rect x="3" y="3" width="18" height="18" rx="4"/></svg>',
        'clinic' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4.8 2.3A.3.3 0 1 0 5 2H4a2 2 0 0 0-2 2v5a6 6 0 0 0 6 6v0a6 6 0 0 0 6-6V4a2 2 0 0 0-2-2h-1a.2.2 0 1 0 .3.3"/><path d="M8 15v1a6 6 0 0 0 6 6v0a6 6 0 0 0 6-6v-4"/><circle cx="20" cy="10" r="2"/></svg>',
        'lab' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 3h6M10 3v6l-5 9a2 2 0 0 0 1.7 3h10.6A2 2 0 0 0 19 18l-5-9V3"/></svg>',
        'hotel' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 7v11M3 14h18M21 18V11a3 3 0 0 0-3-3H9v6"/><circle cx="6.5" cy="10.5" r="1.5"/></svg>',
        'food' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 2v7c0 1.1.9 2 2 2h4a2 2 0 0 0 2-2V2M7 2v20M21 15V2a5 5 0 0 0-5 5v6c0 1.1.9 2 2 2h3Zm0 0v7"/></svg>',
        'school' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="m4 6 8-4 8 4-8 4-8-4Z"/><path d="M6 10v5c3 3 9 3 12 0v-5"/><path d="M22 6v6"/></svg>',
        'electronics' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="2" y="3" width="20" height="14" rx="2"/><path d="M8 21h8M12 17v4"/></svg>',
        'mobile' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="5" y="2" width="14" height="20" rx="2"/><path d="M12 18h.01"/></svg>',
        'bolt' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2"/></svg>',
        'travel' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M19 17h2l.6-2.4A2 2 0 0 0 19.7 12H4.3a2 2 0 0 0-1.9 2.6L3 17h2"/><path d="M5 12 7 7h10l2 5"/><circle cx="7.5" cy="17" r="2"/><circle cx="16.5" cy="17" r="2"/></svg>',
        'home' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="m3 9 9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/></svg>',
        'event' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="4" width="18" height="18" rx="2"/><path d="M16 2v4M8 2v4M3 10h18"/></svg>',
        'truck' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="1" y="3" width="15" height="13"/><polygon points="16 8 20 8 23 11 23 16 16 16 16 8"/><circle cx="5.5" cy="18.5" r="2.5"/><circle cx="18.5" cy="18.5" r="2.5"/></svg>',
        'briefcase' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="2" y="7" width="20" height="14" rx="2"/><path d="M16 7V5a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v2"/></svg>',
        'print' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="6 9 6 2 18 2 18 9"/><path d="M6 18H4a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-2"/><rect x="6" y="14" width="12" height="8"/></svg>',
        'chart' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="22 7 13.5 15.5 8.5 10.5 2 17"/><polyline points="16 7 22 7 22 13"/></svg>',
        'search' => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"><circle cx="11" cy="11" r="7"/><path d="m21 21-4.35-4.35"/></svg>',
        'pin' => '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/></svg>',
        'phone' => '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3"><path d="M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 .7 2.81 2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45 12.84 12.84 0 0 0 2.81.7A2 2 0 0 1 22 16.92z"/></svg>',
        default => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/></svg>',
    };
}

function hc_jd_listing_row(array $it): string {
    $prefix = match ($it['listing_type'] ?? 'business') { 'services' => 'service', 'jobs' => 'job', default => 'business' };
    $url = "/{$prefix}/" . hc_city_slug((string)$it['title'], $it['city'] ?? 'Hingoli', $prefix) . '-' . (int)$it['listing_id'];
    $img = !empty($it['main_image_url']) ? (string)$it['main_image_url'] : HC_SEO_LOGO;
    $loc = trim((string)($it['location'] ?: $it['city'] ?: 'Hingoli'));
    $phoneRaw = trim((string)($it['business_phone'] ?? $it['gp_phone'] ?? $it['owner_phone'] ?? ''));
    $digits = preg_replace('/\D+/', '', $phoneRaw) ?? '';
    $last10 = strlen($digits) >= 10 ? substr($digits, -10) : '';
    $rating = (float)($it['avg_rating'] ?? 0);
    $reviews = (int)($it['review_count'] ?? 0);
    $gpRating = (float)($it['gp_rating'] ?? 0);
    $gpReviews = (int)($it['gp_reviews'] ?? 0);
    $gpMapsUri = trim((string)($it['gp_maps_uri'] ?? ''));
    $isVerified = !empty($it['is_verified']);
    $catLbl = trim((string)($it['gp_type'] ?? $it['subcat_name'] ?? $it['cat_name'] ?? ucfirst($prefix)));
    $desc = trim(strip_tags((string)($it['description'] ?? '')));

    $priceTag = '';
    if (($it['listing_type'] ?? '') === 'jobs' && (float)($it['salary_min'] ?? 0) > 0) {
        $priceTag = hc_format_inr($it['salary_min']) . ((float)($it['salary_max'] ?? 0) > 0 ? ' - ' . hc_format_inr($it['salary_max']) : '') . ' / mo';
    } elseif ((float)($it['price_min'] ?? 0) > 0) {
        $priceTag = hc_format_inr($it['price_min']) . ' onwards';
    }

    $verifiedHtml = $isVerified ? '<span class="jd-verified">✓ Verified</span>' : '';
    if ($rating > 0) {
        $ratingHtml = '<span class="jd-rating-pill">' . number_format($rating, 1) . ' ★</span><span>' . ($reviews > 0 ? $reviews . ' Ratings' : 'Rated') . '</span>';
    } elseif ($gpRating > 0) {
        $gLink = $gpMapsUri !== '' ? ' <a href="' . e($gpMapsUri) . '" target="_blank" rel="nofollow noopener" style="color:#0B63B8;font-weight:600">on Google</a>' : ' on Google';
        $ratingHtml = '<span class="jd-rating-pill">' . number_format($gpRating, 1) . ' ★</span><span>' . ($gpReviews > 0 ? $gpReviews . ' reviews' : 'Rated') . $gLink . '</span>';
    } else {
        $ratingHtml = '<span class="jd-rating-pill neutral">New</span><span>Listed in Hingoli</span>';
    }
    $dirUrl = (!empty($it['latitude']) && !empty($it['longitude']))
        ? 'https://www.google.com/maps/search/?api=1&query=' . rawurlencode($it['latitude'] . ',' . $it['longitude'])
        : 'https://www.google.com/maps/search/?api=1&query=' . rawurlencode($it['title'] . ' ' . $loc . ' Hingoli');

    $html = '<article class="jd-row-card">';
    $html .= '<a class="jd-thumb" href="' . e($url) . '"><img src="' . e($img) . '" alt="' . e($it['title']) . ' in Hingoli" loading="lazy"></a>';
    $html .= '<div class="jd-info">';
    $html .= '<div class="jd-title-line"><a class="jd-title" href="' . e($url) . '">' . e($it['title']) . $verifiedHtml . '</a></div>';
    $html .= '<div class="jd-rating-row">' . $ratingHtml . '</div>';
    $html .= '<div class="jd-addr">' . hc_jd_svg('pin') . '<span>' . e($loc) . '</span></div>';
    if ($desc !== '') {
        $html .= '<p class="jd-snippet">' . e(mb_substr($desc, 0, 180)) . '</p>';
    }
    $html .= '<div class="jd-tags"><span class="jd-tag">' . e($catLbl) . '</span>'
        . ($priceTag !== '' ? '<span class="jd-tag" style="background:#EEF2FF;color:#0B63B8;font-weight:700">' . e($priceTag) . '</span>' : '')
        . '</div>';
    $html .= '<div class="jd-action-row">';
    if ($last10 !== '') {
        $html .= '<a class="jd-btn jd-btn-call" href="tel:+91' . e($last10) . '">' . hc_jd_svg('phone') . 'Call Now</a>';
    }
    $html .= '<a class="jd-btn jd-btn-dir" target="_blank" rel="noopener" href="' . e($dirUrl) . '">' . hc_jd_svg('pin') . 'Directions</a>';
    $html .= '<a class="jd-btn jd-btn-outline" href="' . e($url) . '">Details</a>';
    $html .= '<a class="jd-btn jd-btn-app" href="' . e(HC_SEO_TRACK_URL) . '" rel="nofollow sponsored">Chat in App</a>';
    $html .= '</div></div></article>';
    return $html;
}

function hc_render_directory(PDO $pdo): void {
    $q = trim((string)($_GET['q'] ?? ''));
    $totalListings = (int)$pdo->query("SELECT COUNT(*) FROM listings WHERE status = 'active'")->fetchColumn();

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

    // Justdial-style Search Hero
    $html = '<div class="crumbs"><a href="/">Home</a> › <span>Hingoli Directory</span></div>';
    $html .= '<section class="jd-search-hero">';
    $html .= '<h1>Search across <span>' . number_format($totalListings) . '+</span> Businesses &amp; Services in Hingoli</h1>';
    $html .= '<p>हिंगोली शहरातील रुग्णालये, हॉटेल्स, रेस्टॉरंट्स, शाळा, इलेक्ट्रिशियन, प्लंबर, नोकऱ्या व दुकाने थेट शोधा.</p>';
    $html .= '<form class="jd-search-bar" action="/explore" method="get">';
    $html .= '<div class="jd-loc-box">' . hc_jd_svg('pin') . 'Hingoli, MH</div>';
    $html .= '<input type="text" name="q" value="' . e($q) . '" placeholder="Search hospitals, hotels, restaurants, electricians, Gandhi Chowk..." autocomplete="off">';
    $html .= '<button type="submit" class="jd-search-btn"><span style="width:16px;height:16px;display:inline-flex">' . hc_jd_svg('search') . '</span>Search</button>';
    $html .= '</form></section>';

    // If user searched, show live Justdial horizontal results layout!
    if ($q !== '') {
        $like = '%' . $q . '%';
        $st = $pdo->prepare("
            SELECT l.listing_id, l.listing_type, l.title, l.description, l.location, l.city, l.latitude, l.longitude,
                   l.main_image_url, l.avg_rating, l.review_count, l.is_verified,
                   bl.business_phone, u.phone AS owner_phone,
                   c.name AS cat_name, sc.name AS subcat_name,
                   sl.price_min, jl.salary_min, jl.salary_max,
                   gp.google_rating AS gp_rating, gp.google_review_count AS gp_reviews, gp.google_maps_uri AS gp_maps_uri, gp.phone_national AS gp_phone, gp.primary_type AS gp_type
            FROM listings l
            LEFT JOIN business_listings bl ON bl.listing_id = l.listing_id
            LEFT JOIN services_listings sl ON sl.listing_id = l.listing_id
            LEFT JOIN job_listings jl ON jl.listing_id = l.listing_id
            LEFT JOIN users u ON u.user_id = l.user_id
            LEFT JOIN categories c ON c.category_id = l.category_id
            LEFT JOIN categories sc ON sc.category_id = l.subcategory_id
            LEFT JOIN listing_google_places gp ON gp.listing_id = l.listing_id AND gp.match_status = 'applied'
            WHERE l.status = 'active'
              AND (l.title LIKE ? OR l.description LIKE ? OR l.location LIKE ? OR c.name LIKE ? OR sc.name LIKE ? OR c.name_mr LIKE ? OR sc.name_mr LIKE ?)
            ORDER BY l.is_verified DESC, l.is_featured DESC, COALESCE(NULLIF(l.avg_rating,0), gp.google_rating, 0) DESC, l.listing_id DESC
            LIMIT 60
        ");
        $st->execute([$like, $like, $like, $like, $like, $like, $like]);
        $results = $st->fetchAll();

        $html .= '<div class="jd-sec-head"><h2>Results for "' . e($q) . '" in Hingoli</h2><span class="meta">' . count($results) . ' Found</span></div>';
        $html .= '<div class="jd-layout"><div class="jd-list">';
        if (empty($results)) {
            $html .= '<div class="hero"><h3>No exact match for "' . e($q) . '"</h3><p class="sub">Try broader keywords like Hospital, Hotel, Restaurant, School, Electrician, or Gandhi Chowk.</p><a class="btn-primary" href="/explore">Clear Search</a></div>';
        } else {
            foreach ($results as $r) {
                $html .= hc_jd_listing_row($r);
            }
        }
        $html .= '</div>';
        $html .= '<aside class="jd-sidebar"><div class="jd-panel"><h3>Top Categories</h3><div class="jd-side-list">';
        foreach (array_slice($grouped['business'], 0, 10) as $sc) {
            $html .= '<a class="jd-side-link" href="/hingoli/' . e($sc['_slug']) . '"><span>' . e($sc['name']) . '</span><span class="cnt">' . (int)$sc['cnt'] . '</span></a>';
        }
        $html .= '</div></div></aside></div>';
    } else {
        // Signature 16-Tile Rounded Icon Grid (real counts & links!)
        $tiles = [
            ['Hospital', '/hingoli/hospital', 'hospital', '#FEE2E2', '#DC2626', '52+'],
            ['Clinics', '/hingoli/clinic', 'clinic', '#FCE7F3', '#DB2777', '37+'],
            ['Diagnostics', '/hingoli/diagnostic-center', 'lab', '#EDE9FE', '#7C3AED', '49+'],
            ['Hotels', '/hingoli/lodges-hotels', 'hotel', '#DBEAFE', '#1D4ED8', '56+'],
            ['Restaurants', '/hingoli/restaurants', 'food', '#FFEDD5', '#EA580C', '51+'],
            ['Schools', '/hingoli/schools', 'school', '#DCFCE7', '#16A34A', '48+'],
            ['Electronics', '/hingoli/electronics-shop', 'electronics', '#E0F2FE', '#0284C7', '26+'],
            ['Mobile Shops', '/hingoli/mobile-shop', 'mobile', '#FEF3C7', '#D97706', '11+'],
            ['Electrical', '/hingoli/electrical-shop', 'bolt', '#FEF9C3', '#CA8A04', '15+'],
            ['Travel Agency', '/hingoli/travel-agency', 'travel', '#E0E7FF', '#4F46E5', '7+'],
            ['Home Services', '/hingoli/home-services', 'home', '#CCFBF1', '#0D9488', '12+'],
            ['Event Services', '/hingoli/event-services', 'event', '#FAE8FF', '#C026D3', '12+'],
            ['Transport', '/hingoli/transport-logistics', 'truck', '#F1F5F9', '#334155', '6+'],
            ['Jobs', '/hingoli/sales-marketing', 'briefcase', '#DBEAFE', '#1E40AF', '11+'],
            ['Xerox & Print', '/hingoli-xerox-print-delivery', 'print', '#DCFCE7', '#15803D', 'Home'],
            ['Live Rates', '/hingoli-live-rates', 'chart', '#FEF3C7', '#B45309', 'Daily'],
        ];
        $html .= '<div class="jd-cat-grid">';
        foreach ($tiles as [$label, $href, $icon, $bg, $fg, $sub]) {
            $html .= '<a class="jd-cat-tile" href="' . e($href) . '">'
                . '<div class="jd-cat-icon" style="background:' . $bg . ';color:' . $fg . '">' . hc_jd_svg($icon) . '</div>'
                . '<span class="lbl">' . e($label) . '</span>'
                . '<small>' . e($sub) . '</small></a>';
        }
        $html .= '</div>';

        // 4 Justdial Promo Vertical Cards
        $html .= '<div class="jd-promo-row">';
        $html .= '<a class="jd-promo-card" href="/hingoli-auto-bike-cab-booking" style="background:linear-gradient(135deg,#0B63B8,#1D4ED8)"><div><strong>Auto, Bike &amp; Cab</strong><p>Book rides across Hingoli at fixed transparent fares.</p></div><span class="jd-promo-cta">View Fares →</span></a>';
        $html .= '<a class="jd-promo-card" href="/hingoli/home-services" style="background:linear-gradient(135deg,#0F766E,#0D9488)"><div><strong>Home Services</strong><p>Trusted plumbers, electricians, AC &amp; repair experts.</p></div><span class="jd-promo-cta">Explore →</span></a>';
        $html .= '<a class="jd-promo-card" href="/hingoli-xerox-print-delivery" style="background:linear-gradient(135deg,#C2410C,#EA580C)"><div><strong>Xerox &amp; Print</strong><p>Upload PDF/photos &amp; get prints delivered home.</p></div><span class="jd-promo-cta">Order Print →</span></a>';
        $html .= '<a class="jd-promo-card" href="/hingoli-live-rates" style="background:linear-gradient(135deg,#1E1B4B,#4338CA)"><div><strong>Today Mandi Bhav</strong><p>Live Soyabean, Halad, Kapus, Gold &amp; Silver rates.</p></div><span class="jd-promo-cta">Check Rates →</span></a>';
        $html .= '</div>';

        // Featured / Top-Rated Real Listings in Hingoli
        $topStmt = $pdo->query("
            SELECT l.listing_id, l.listing_type, l.title, l.description, l.location, l.city, l.latitude, l.longitude,
                   l.main_image_url, l.avg_rating, l.review_count, l.is_verified,
                   bl.business_phone, u.phone AS owner_phone,
                   c.name AS cat_name, sc.name AS subcat_name,
                   sl.price_min, jl.salary_min, jl.salary_max,
                   gp.google_rating AS gp_rating, gp.google_review_count AS gp_reviews, gp.google_maps_uri AS gp_maps_uri, gp.phone_national AS gp_phone, gp.primary_type AS gp_type
            FROM listings l
            LEFT JOIN business_listings bl ON bl.listing_id = l.listing_id
            LEFT JOIN services_listings sl ON sl.listing_id = l.listing_id
            LEFT JOIN job_listings jl ON jl.listing_id = l.listing_id
            LEFT JOIN users u ON u.user_id = l.user_id
            LEFT JOIN categories c ON c.category_id = l.category_id
            LEFT JOIN categories sc ON sc.category_id = l.subcategory_id
            LEFT JOIN listing_google_places gp ON gp.listing_id = l.listing_id AND gp.match_status = 'applied'
            WHERE l.status = 'active' AND l.main_image_url IS NOT NULL AND l.main_image_url != ''
            ORDER BY l.is_featured DESC, l.is_verified DESC, COALESCE(NULLIF(l.avg_rating,0), gp.google_rating, 0) DESC, l.listing_id DESC
            LIMIT 10
        ");
        $topListings = $topStmt->fetchAll();

        $topAreas = $pdo->query("
            SELECT TRIM(location) AS loc, COUNT(*) AS cnt
            FROM listings
            WHERE status = 'active' AND location IS NOT NULL AND TRIM(location) != '' AND LOWER(TRIM(location)) != 'hingoli'
            GROUP BY TRIM(location)
            ORDER BY cnt DESC
            LIMIT 10
        ")->fetchAll();

        $html .= '<div class="jd-sec-head"><h2>Top Listed Businesses &amp; Services in Hingoli</h2><span class="meta">Showing ' . count($topListings) . ' of ' . number_format($totalListings) . '</span></div>';
        $html .= '<div class="jd-layout"><div class="jd-list">';
        foreach ($topListings as $tl) {
            $html .= hc_jd_listing_row($tl);
        }
        $html .= '</div>';

        // Sidebar: Popular Areas + Quick Links
        $html .= '<aside class="jd-sidebar">';
        $html .= '<div class="jd-panel"><h3>Popular Areas in Hingoli</h3><div class="jd-side-list">';
        foreach ($topAreas as $area) {
            $html .= '<a class="jd-side-link" href="/explore?q=' . rawurlencode((string)$area['loc']) . '"><span>' . e($area['loc']) . '</span><span class="cnt">' . (int)$area['cnt'] . '</span></a>';
        }
        $html .= '</div></div>';
        $html .= '<div class="jd-panel" style="background:linear-gradient(135deg,#074A8C,#0B63B8);color:#fff;border:none">'
            . '<h3 style="color:#fff">Free Hingoli Connect App</h3>'
            . '<p style="font-size:13px;color:#dbeafe;margin:0 0 12px">Call directly, chat in Marathi, book Auto/Bike/Cab &amp; track live mandi rates.</p>'
            . '<a class="jd-btn jd-btn-app" style="width:100%;justify-content:center" href="' . e(HC_SEO_TRACK_URL) . '" rel="nofollow sponsored">Download Free App →</a></div>';
        $html .= '</aside></div>';
    }

    // Complete Directory Index (3 clean columns)
    $html .= '<div class="jd-sec-head" style="margin-top:30px"><h2>Browse All Hingoli Categories</h2><span class="meta">' . count($seen) . ' Active Categories</span></div>';
    $html .= '<div class="jd-dir-cols">';
    foreach ([['Businesses & Shops', $grouped['business']], ['Home & Local Services', $grouped['services']], ['Jobs in Hingoli', $grouped['jobs']]] as [$hTitle, $list]) {
        if (empty($list)) continue;
        $html .= '<div class="jd-dir-box"><h3>' . e($hTitle) . '</h3><div class="jd-dir-links">';
        foreach ($list as $c) {
            $html .= '<a href="/hingoli/' . e($c['_slug']) . '">' . e($c['name']) . ' (' . (int)$c['cnt'] . ')</a>';
        }
        $html .= '</div></div>';
    }
    $html .= '</div>';

    hc_render_shell([
        'title' => ($q !== '' ? "Search '{$q}' in Hingoli | Hingoli Connect Directory" : 'Hingoli Directory — Businesses, Hospitals, Hotels, Services & Jobs | Hingoli Connect'),
        'description' => 'Justdial-style local directory for Hingoli, Maharashtra. Search verified hospitals, clinics, hotels, restaurants, schools, shops, services & jobs on Hingoli Connect.',
        'canonical' => HC_SEO_BASE . '/explore',
        'robots' => $q !== '' ? 'noindex, follow' : 'index, follow',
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

    $sort = (string)($_GET['sort'] ?? 'top');
    $orderSql = match ($sort) {
        'verified' => 'l.is_verified DESC, l.avg_rating DESC, l.listing_id DESC',
        'reviews' => 'l.review_count DESC, l.avg_rating DESC, l.listing_id DESC',
        'az' => 'l.title ASC',
        default => 'l.is_featured DESC, l.is_verified DESC, l.avg_rating DESC, l.listing_id DESC',
    };

    $cid = (int)$cat['category_id'];
    $stmt = $pdo->prepare("
        SELECT l.listing_id, l.listing_type, l.title, l.description, l.location, l.city, l.latitude, l.longitude,
               l.main_image_url, l.avg_rating, l.review_count, l.is_verified,
               bl.business_phone, u.phone AS owner_phone,
               c.name AS cat_name, sc.name AS subcat_name,
               sl.price_min, sl.price_max, jl.salary_min, jl.salary_max,
               gp.google_rating AS gp_rating, gp.google_review_count AS gp_reviews, gp.google_maps_uri AS gp_maps_uri, gp.phone_national AS gp_phone, gp.primary_type AS gp_type
        FROM listings l
        LEFT JOIN business_listings bl ON bl.listing_id = l.listing_id
        LEFT JOIN services_listings sl ON sl.listing_id = l.listing_id
        LEFT JOIN job_listings jl ON jl.listing_id = l.listing_id
        LEFT JOIN users u ON u.user_id = l.user_id
        LEFT JOIN categories c ON c.category_id = l.category_id
        LEFT JOIN categories sc ON sc.category_id = l.subcategory_id
        LEFT JOIN listing_google_places gp ON gp.listing_id = l.listing_id AND gp.match_status = 'applied'
        WHERE l.status = 'active' AND (l.category_id = ? OR l.subcategory_id = ?)
        ORDER BY {$orderSql}
        LIMIT 80
    ");
    $stmt->execute([$cid, $cid]);
    $items = $stmt->fetchAll();
    if (empty($items)) { hc_404('No active listings in this category yet'); return; }

    // Sidebar related populated categories
    $relCats = $pdo->query("
        SELECT c.category_id, c.name, c.slug, COUNT(l.listing_id) AS cnt
        FROM categories c
        JOIN listings l ON l.status = 'active' AND (l.category_id = c.category_id OR l.subcategory_id = c.category_id)
        WHERE c.is_active = 1 AND c.category_id != {$cid}
        GROUP BY c.category_id, c.name, c.slug
        ORDER BY cnt DESC LIMIT 12
    ")->fetchAll();

    $nameEn = (string)$cat['name'];
    $nameMr = trim((string)($cat['name_mr'] ?? ''));
    $titleMrPart = ($nameMr !== '' && strcasecmp($nameMr, $nameEn) !== 0) ? " ({$nameMr})" : '';
    $cnt = count($items);

    $itemList = [];
    $rowsHtml = '<div class="jd-list">';
    foreach ($items as $i => $it) {
        $rowsHtml .= hc_jd_listing_row($it);
        if ($i < 20) {
            $prefix = match ($it['listing_type']) { 'services' => 'service', 'jobs' => 'job', default => 'business' };
            $url = "/{$prefix}/" . hc_city_slug((string)$it['title'], $it['city'] ?? 'Hingoli', $prefix) . '-' . (int)$it['listing_id'];
            $itemList[] = ['@type' => 'ListItem', 'position' => $i + 1, 'name' => (string)$it['title'], 'url' => HC_SEO_BASE . $url];
        }
    }
    $rowsHtml .= '</div>';

    $html = '<div class="crumbs"><a href="/">Home</a> › <a href="/explore">Directory</a> › <span>' . e($nameEn) . '</span></div>';
    $html .= '<section class="jd-search-hero" style="padding:20px">';
    $html .= '<span class="badge badge-amber">' . $cnt . ' Listings in Hingoli</span>';
    $html .= '<h1>Best ' . e($nameEn) . ' in <span>Hingoli</span>' . e($titleMrPart) . '</h1>';
    $html .= '<p>हिंगोलीमधील ' . $cnt . ' सर्वोत्तम ' . e($nameMr ?: $nameEn) . ' — फोन नंबर, पत्ता, फोटो व रेटिंग पहा.</p>';
    $html .= '<form class="jd-search-bar" action="/explore" method="get">'
        . '<div class="jd-loc-box">' . hc_jd_svg('pin') . 'Hingoli, MH</div>'
        . '<input type="text" name="q" placeholder="Search another business or service in Hingoli...">'
        . '<button type="submit" class="jd-search-btn"><span style="width:16px;height:16px;display:inline-flex">' . hc_jd_svg('search') . '</span>Search</button>'
        . '</form></section>';

    // Sort pills
    $html .= '<div class="jd-sort-bar">';
    foreach (['top' => 'Top Rated', 'verified' => 'Verified', 'reviews' => 'Most Reviewed', 'az' => 'A - Z'] as $sKey => $sLabel) {
        $act = ($sort === $sKey) ? ' is-active' : '';
        $html .= '<a class="jd-sort-pill' . $act . '" href="/hingoli/' . e($slug) . '?sort=' . $sKey . '">' . e($sLabel) . '</a>';
    }
    $html .= '</div>';

    $html .= '<div class="jd-layout">' . $rowsHtml . '<aside class="jd-sidebar">';
    $html .= '<div class="jd-panel"><h3>Related Categories</h3><div class="jd-side-list">';
    foreach ($relCats as $rc) {
        $rs = hc_slug((string)($rc['slug'] ?: $rc['name']), 'cat-' . $rc['category_id']);
        $html .= '<a class="jd-side-link" href="/hingoli/' . e($rs) . '"><span>' . e($rc['name']) . '</span><span class="cnt">' . (int)$rc['cnt'] . '</span></a>';
    }
    $html .= '</div></div>';
    $html .= '<div class="jd-panel" style="background:linear-gradient(135deg,#074A8C,#0B63B8);color:#fff;border:none">'
        . '<h3 style="color:#fff">List Your Business Free</h3>'
        . '<p style="font-size:13px;color:#dbeafe;margin:0 0 12px">Get direct calls &amp; leads from Hingoli customers on Hingoli Connect.</p>'
        . '<a class="jd-btn jd-btn-app" style="width:100%;justify-content:center" href="' . e(HC_SEO_TRACK_URL) . '" rel="nofollow sponsored">Open in App →</a></div>';
    $html .= '</aside></div>';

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
               bl.business_phone, bl.business_email, bl.website_url, bl.business_type,
               sl.experience_years, sl.availability, sl.price_min AS svc_pmin, sl.price_max AS svc_pmax,
               jl.employment_type, jl.salary_min, jl.salary_max, jl.salary_period, jl.education_required, jl.vacancies,
               u.phone AS owner_phone,
               gp.google_place_id, gp.matched_address AS gp_address, gp.matched_lat AS gp_lat, gp.matched_lng AS gp_lng, gp.match_status AS gp_status,
               gp.primary_type AS gp_type, gp.phone_national AS gp_phone, gp.website_url AS gp_website,
               gp.google_rating AS gp_rating, gp.google_review_count AS gp_reviews, gp.opening_hours_json AS gp_hours_json, gp.google_maps_uri AS gp_maps_uri
        FROM listings l
        LEFT JOIN categories c ON c.category_id = l.category_id
        LEFT JOIN categories sc ON sc.category_id = l.subcategory_id
        LEFT JOIN business_listings bl ON bl.listing_id = l.listing_id
        LEFT JOIN services_listings sl ON sl.listing_id = l.listing_id
        LEFT JOIN job_listings jl ON jl.listing_id = l.listing_id
        LEFT JOIN users u ON u.user_id = l.user_id
        LEFT JOIN listing_google_places gp ON gp.listing_id = l.listing_id AND gp.match_status = 'applied'
        WHERE l.listing_id = ? AND l.status = 'active'
        LIMIT 1
    ");
    $stmt->execute([$id]);
    $row = $stmt->fetch();
    if (!$row) { hc_404('Listing not found'); return; }

    $prefix = match ($row['listing_type']) { 'services' => 'service', 'jobs' => 'job', default => 'business' };
    $slug = hc_city_slug((string)$row['title'], $row['city'] ?? 'Hingoli', $prefix);
    $canonicalPath = "/{$prefix}/{$slug}-{$id}";
    hc_ensure_canonical_redirect($canonicalPath);
    $canonical = HC_SEO_BASE . $canonicalPath;

    $imgsStmt = $pdo->prepare("SELECT image_url, alt_text FROM listing_images WHERE listing_id = ? ORDER BY sort_order, image_id LIMIT 12");
    $imgsStmt->execute([$id]);
    $gallery = $imgsStmt->fetchAll();

    // Real price list / services offered
    $plStmt = $pdo->prepare("SELECT item_name, item_description, price, discounted_price, price_unit FROM listing_price_list WHERE listing_id = ? AND is_active = 1 ORDER BY is_popular DESC, sort_order, item_id LIMIT 20");
    $plStmt->execute([$id]);
    $priceList = $plStmt->fetchAll();

    // Real approved customer reviews
    $rvStmt = $pdo->prepare("SELECT r.rating, r.title, r.content, r.created_at, u.username FROM reviews r LEFT JOIN users u ON u.user_id = r.reviewer_id WHERE r.listing_id = ? AND r.is_approved = 1 ORDER BY r.created_at DESC LIMIT 10");
    $rvStmt->execute([$id]);
    $reviews = $rvStmt->fetchAll();

    $phone = trim((string)($row['business_phone'] ?: $row['gp_phone'] ?: $row['owner_phone'] ?: ''));
    $digits = preg_replace('/\D+/', '', $phone) ?? '';
    $last10 = strlen($digits) >= 10 ? substr($digits, -10) : '';
    $websiteFinal = trim((string)($row['website_url'] ?: $row['gp_website'] ?: ''));
    $gpRating = (float)($row['gp_rating'] ?? 0);
    $gpReviews = (int)($row['gp_reviews'] ?? 0);
    $gpMapsUri = trim((string)($row['gp_maps_uri'] ?? ''));
    $gpHours = !empty($row['gp_hours_json']) ? (json_decode((string)$row['gp_hours_json'], true) ?: []) : [];
    $catName = (string)($row['subcat_name'] ?: $row['cat_name'] ?: 'Local Business');
    $catNameMr = trim((string)($row['subcat_name_mr'] ?: $row['cat_name_mr'] ?: $catName));
    $catSlug = hc_slug((string)($row['subcat_slug'] ?: $row['cat_slug'] ?: $catName), '');
    $city = trim((string)($row['city'] ?: 'Hingoli'));
    $locShort = trim((string)($row['location'] ?: $city));
    $fullAddr = trim((string)($row['gp_address'] ?: $locShort . ', ' . $city . ', Maharashtra'));
    $lat = !empty($row['latitude']) ? $row['latitude'] : ($row['gp_lat'] ?? null);
    $lng = !empty($row['longitude']) ? $row['longitude'] : ($row['gp_lng'] ?? null);
    $cover = !empty($row['main_image_url']) ? (string)$row['main_image_url'] : (!empty($gallery[0]['image_url']) ? (string)$gallery[0]['image_url'] : HC_SEO_LOGO);
    $mapsUrl = $gpMapsUri !== '' ? $gpMapsUri : ((!empty($lat) && !empty($lng))
        ? 'https://www.google.com/maps/search/?api=1&query=' . rawurlencode($lat . ',' . $lng)
        : 'https://www.google.com/maps/search/?api=1&query=' . rawurlencode($row['title'] . ' ' . $fullAddr));
    if ($gpMapsUri === '' && !empty($row['google_place_id'])) {
        $mapsUrl .= '&query_place_id=' . rawurlencode((string)$row['google_place_id']);
    }

    // Build rich factual description when DB description is short/empty
    $rawDesc = trim((string)($row['description'] ?? ''));
    $autoDescEn = "{$row['title']} is a listed {$catName} in {$locShort}, {$city}, Maharashtra"
        . ($row['is_verified'] ? ', verified on Hingoli Connect.' : ' on Hingoli Connect.')
        . " Full address: {$fullAddr}."
        . ($last10 !== '' ? " Contact phone: +91 {$last10}." : '')
        . " Get directions, check photos, view details, and connect directly through the Hingoli Connect app.";
    $autoDescMr = "{$row['title']} हे {$locShort}, {$city} येथील {$catNameMr} आहे. पत्ता, संपर्क क्रमांक, फोटो आणि गुगल मॅप्स दिशा-निर्देश पाहण्यासाठी Hingoli Connect अ‍ॅप वापरा.";

    $html = '<div class="crumbs"><a href="/">Home</a> › <a href="/explore">Directory</a>';
    if ($catSlug !== '') $html .= ' › <a href="/hingoli/' . e($catSlug) . '">' . e($catName) . '</a>';
    $html .= ' › <span>' . e($row['title']) . '</span></div>';

    $html .= '<div class="hero">';
    if (!empty($row['main_image_url'])) {
        $html .= '<img class="hero-cover" src="' . e($cover) . '" alt="' . e($row['title']) . ' — ' . e($catName) . ' in ' . e($city) . '">';
    }
    $html .= '<span class="badge">' . e($catName) . ($row['is_verified'] ? ' • Verified' : '') . '</span>';
    $html .= '<h1>' . e($row['title']) . ' — ' . e($city) . '</h1>';
    $metaBits = [e($locShort)];
    if ((float)$row['avg_rating'] > 0) {
        $metaBits[] = '★ ' . number_format((float)$row['avg_rating'], 1) . ' (' . (int)$row['review_count'] . ' reviews)';
    } elseif ($gpRating > 0) {
        $metaBits[] = '★ ' . number_format($gpRating, 1) . ' (' . $gpReviews . ' Google reviews)';
    }
    if (!empty($row['gp_type'])) {
        $metaBits[] = e((string)$row['gp_type']);
    }
    if ($row['listing_type'] === 'jobs' && (float)($row['salary_min'] ?? 0) > 0) {
        $metaBits[] = 'Salary: ' . hc_format_inr($row['salary_min']) . ((float)($row['salary_max'] ?? 0) > 0 ? ' – ' . hc_format_inr($row['salary_max']) : '');
    }
    $html .= '<p class="sub">' . implode(' • ', $metaBits) . '</p>';

    $html .= '<div class="actions">';
    if ($last10 !== '') {
        $html .= '<a class="btn-green" href="tel:+91' . e($last10) . '">Call Now (+91 ' . e($last10) . ')</a>';
    }
    $html .= '<a class="btn-outline" target="_blank" rel="noopener" href="' . e($mapsUrl) . '">Google Maps Directions</a>';
    $html .= '<a class="btn-app" href="' . e(HC_SEO_TRACK_URL) . '" rel="nofollow sponsored">Chat / Book in App →</a>';
    $html .= '</div>';

    // Quick Info Fact Sheet Grid (real DB fields only)
    $facts = [
        ['Category', $catName . ($catNameMr !== '' && strcasecmp($catNameMr, $catName) !== 0 ? " ({$catNameMr})" : '')],
        ['Address', $fullAddr],
        ['City / District', $city . ', Maharashtra'],
    ];
    if ($last10 !== '') $facts[] = ['Phone', '+91 ' . $last10];
    if (!empty($row['gp_type'])) $facts[] = ['Google Type', (string)$row['gp_type']];
    if ($gpRating > 0) $facts[] = ['Google Rating', number_format($gpRating, 1) . ' ★ (' . $gpReviews . ' reviews on Google Maps)'];
    if (!empty($row['business_email'])) $facts[] = ['Email', (string)$row['business_email']];
    if ($websiteFinal !== '') $facts[] = ['Website', $websiteFinal];
    if (!empty($row['availability'])) $facts[] = ['Availability', (string)$row['availability']];
    if (!empty($row['experience_years']) && (int)$row['experience_years'] > 0) $facts[] = ['Experience', (int)$row['experience_years'] . '+ Years'];
    if (!empty($row['education_required'])) $facts[] = ['Education', (string)$row['education_required']];
    if (!empty($row['vacancies']) && (int)$row['vacancies'] > 0) $facts[] = ['Vacancies', (string)(int)$row['vacancies']];

    $html .= '<h2 class="sec">About ' . e($row['title']) . '</h2>';
    if (mb_strlen($rawDesc) >= 30) {
        $html .= '<p style="margin:6px 0 12px;color:#1e293b;white-space:pre-line">' . e($rawDesc) . '</p>';
    } else {
        $html .= '<p style="margin:6px 0 8px;color:#1e293b">' . e($autoDescEn) . '</p>';
        $html .= '<p style="margin:0 0 12px;color:#475569;font-size:13.5px">' . e($autoDescMr) . '</p>';
    }

    $html .= '<table class="table" style="margin-top:10px"><tbody>';
    foreach ($facts as [$fk, $fv]) {
        if ($fk === 'Website' && filter_var($fv, FILTER_VALIDATE_URL)) {
            $html .= '<tr><th style="width:160px">' . e($fk) . '</th><td><a href="' . e($fv) . '" target="_blank" rel="nofollow noopener" style="color:#0B63B8;font-weight:600">' . e($fv) . '</a></td></tr>';
        } elseif ($fk === 'Phone') {
            $html .= '<tr><th style="width:160px">' . e($fk) . '</th><td><a href="tel:+91' . e($last10) . '" style="color:#16A34A;font-weight:700">' . e($fv) . '</a></td></tr>';
        } else {
            $html .= '<tr><th style="width:160px">' . e($fk) . '</th><td>' . e($fv) . '</td></tr>';
        }
    }
    $html .= '</tbody></table>';

    if (!empty($gpHours) && is_array($gpHours)) {
        $html .= '<h2 class="sec">Opening Hours <span style="font-size:12px;color:#64748b;font-weight:600">(via Google Maps)</span></h2><table class="table"><tbody>';
        foreach ($gpHours as $hline) {
            $parts = explode(':', (string)$hline, 2);
            $day = trim($parts[0] ?? '');
            $hrs = trim($parts[1] ?? '');
            $html .= '<tr><th style="width:140px">' . e($day) . '</th><td>' . e($hrs) . '</td></tr>';
        }
        $html .= '</tbody></table>';
    }

    if (count($gallery) > 0) {
        $html .= '<h2 class="sec">Photos of ' . e($row['title']) . '</h2><div class="gallery">';
        foreach ($gallery as $g) {
            if (empty($g['image_url'])) continue;
            $html .= '<img src="' . e($g['image_url']) . '" alt="' . e($g['alt_text'] ?: ($row['title'] . ' in ' . $city)) . '" loading="lazy">';
        }
        $html .= '</div>';
    }

    if (!empty($priceList)) {
        $html .= '<h2 class="sec">Services &amp; Price List</h2><table class="table"><thead><tr><th>Service / Item</th><th>Price</th></tr></thead><tbody>';
        foreach ($priceList as $pi) {
            $pr = (float)($pi['discounted_price'] > 0 ? $pi['discounted_price'] : $pi['price']);
            $unit = trim((string)($pi['price_unit'] ?? ''));
            $html .= '<tr><td><strong>' . e($pi['item_name']) . '</strong>' . (!empty($pi['item_description']) ? '<br><span style="color:#64748b;font-size:12px">' . e($pi['item_description']) . '</span>' : '') . '</td>'
                . '<td style="font-weight:800;color:#0B63B8;white-space:nowrap">' . e(hc_format_inr($pr) ?: 'On Call') . ($unit !== '' ? ' / ' . e($unit) : '') . '</td></tr>';
        }
        $html .= '</tbody></table>';
    }

    if (!empty($reviews)) {
        $html .= '<h2 class="sec">Customer Reviews</h2><div style="display:grid;gap:10px">';
        foreach ($reviews as $rv) {
            $html .= '<div style="background:#f8fafc;border:1px solid #e2e8f0;border-radius:12px;padding:12px 14px">'
                . '<div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:4px"><strong>' . e($rv['username'] ?: 'Verified User') . '</strong>'
                . '<span class="jd-rating-pill">' . number_format((float)$rv['rating'], 1) . ' ★</span></div>'
                . (!empty($rv['title']) ? '<div style="font-weight:700;font-size:13.5px;margin-bottom:2px">' . e($rv['title']) . '</div>' : '')
                . '<p style="margin:0;color:#334155;font-size:13.5px">' . e($rv['content']) . '</p></div>';
        }
        $html .= '</div>';
    }

    // Helpful real-data FAQs (+ FAQPage JSON-LD)
    $faqs = [
        [
            "Where is {$row['title']} located?",
            "{$row['title']} is located at {$fullAddr}. You can open turn-by-turn directions directly on Google Maps from this page.",
        ],
        [
            "What category does {$row['title']} belong to?",
            "{$row['title']} is listed under {$catName} ({$catNameMr}) in {$city} on Hingoli Connect.",
        ],
        [
            "How can I contact {$row['title']}?",
            $last10 !== ''
                ? "You can call {$row['title']} directly at +91 {$last10} or connect/chat instantly via the Hingoli Connect app."
                : "You can connect, chat, and check live updates for {$row['title']} through the Hingoli Connect mobile app.",
        ],
    ];
    $html .= '<h2 class="sec">Frequently Asked Questions</h2><div style="display:grid;gap:8px">';
    foreach ($faqs as [$fq, $fa]) {
        $html .= '<details style="background:#f8fafc;border:1px solid #e2e8f0;border-radius:12px;padding:11px 14px">'
            . '<summary style="font-weight:700;cursor:pointer;color:#0F172A">' . e($fq) . '</summary>'
            . '<p style="margin:8px 0 0;color:#475569;font-size:13.5px">' . e($fa) . '</p></details>';
    }
    $html .= '</div>';
    $html .= '</div>';

    // Related listings in same category
    $relCat = (int)($row['subcategory_id'] ?: $row['category_id'] ?: 0);
    if ($relCat > 0) {
        $rs = $pdo->prepare("SELECT listing_id, listing_type, title, location, city, main_image_url FROM listings WHERE status='active' AND listing_id != ? AND (category_id = ? OR subcategory_id = ?) ORDER BY is_featured DESC, listing_id DESC LIMIT 6");
        $rs->execute([$id, $relCat, $relCat]);
        $rels = $rs->fetchAll();
        if (!empty($rels)) {
            $html .= '<h2 class="sec">More ' . e($catName) . ' in ' . e($city) . '</h2><div class="grid">';
            foreach ($rels as $rl) {
                $rp = match ($rl['listing_type']) { 'services' => 'service', 'jobs' => 'job', default => 'business' };
                $rUrl = "/{$rp}/" . hc_city_slug((string)$rl['title'], $rl['city'] ?? $city, $rp) . '-' . (int)$rl['listing_id'];
                $html .= '<a class="card" href="' . e($rUrl) . '">'
                    . '<img src="' . e($rl['main_image_url'] ?: HC_SEO_LOGO) . '" alt="' . e($rl['title']) . '" loading="lazy">'
                    . '<div class="card-body"><div class="card-title">' . e($rl['title']) . '</div>'
                    . '<div class="card-meta">' . e($rl['location'] ?: $city) . '</div></div></a>';
            }
            $html .= '</div>';
        }
    }

    $ld = ($row['listing_type'] === 'jobs') ? [
        '@context' => 'https://schema.org',
        '@type' => 'JobPosting',
        'title' => (string)$row['title'],
        'description' => strip_tags($rawDesc ?: $autoDescEn),
        'datePosted' => substr((string)($row['created_at'] ?: gmdate('Y-m-d')), 0, 10),
        'employmentType' => strtoupper((string)($row['employment_type'] ?: 'FULL_TIME')),
        'hiringOrganization' => ['@type' => 'Organization', 'name' => 'Hingoli Connect Partner', 'sameAs' => HC_SEO_BASE],
        'jobLocation' => ['@type' => 'Place', 'address' => ['@type' => 'PostalAddress', 'addressLocality' => $city, 'addressRegion' => 'MH', 'addressCountry' => 'IN']],
    ] : [
        '@context' => 'https://schema.org',
        '@type' => 'LocalBusiness',
        'name' => (string)$row['title'],
        'description' => strip_tags($rawDesc ?: $autoDescEn),
        'image' => $cover,
        'url' => $canonical,
        'hasMap' => $mapsUrl,
        'address' => ['@type' => 'PostalAddress', 'streetAddress' => $fullAddr, 'addressLocality' => $city, 'addressRegion' => 'Maharashtra', 'addressCountry' => 'IN'],
    ];
    if ($last10 !== '' && $row['listing_type'] !== 'jobs') {
        $ld['telephone'] = '+91' . $last10;
    }
    if ((float)$row['avg_rating'] > 0 && (int)$row['review_count'] > 0 && $row['listing_type'] !== 'jobs') {
        $ld['aggregateRating'] = ['@type' => 'AggregateRating', 'ratingValue' => round((float)$row['avg_rating'], 1), 'reviewCount' => (int)$row['review_count']];
    }

    $faqLd = [
        '@context' => 'https://schema.org',
        '@type' => 'FAQPage',
        'mainEntity' => array_map(fn($pair) => [
            '@type' => 'Question',
            'name' => $pair[0],
            'acceptedAnswer' => ['@type' => 'Answer', 'text' => $pair[1]],
        ], $faqs),
    ];

    hc_render_shell([
        'title' => "{$row['title']} — {$catName} in {$city} | Hingoli Connect",
        'description' => mb_substr(trim(strip_tags($rawDesc ?: $autoDescEn)), 0, 158),
        'canonical' => $canonical,
        'image' => $cover,
        'jsonld' => [$ld, $faqLd],
    ], $html);
}

function hc_render_product(PDO $pdo, int $id): void {
    $st = $pdo->prepare("SELECT * FROM shop_products WHERE product_id = ? AND is_active = 1 LIMIT 1");
    $st->execute([$id]);
    $p = $st->fetch();
    if (!$p) { hc_404('Product not found'); return; }
    $slug = hc_city_slug((string)$p['product_name'], 'Hingoli', 'product');
    $canonicalPath = "/product/{$slug}-{$id}";
    hc_ensure_canonical_redirect($canonicalPath);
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
    $slug = hc_city_slug((string)$o['product_name'], $o['city'] ?? 'Hingoli', 'used');
    $canonicalPath = "/used/{$slug}-{$id}";
    hc_ensure_canonical_redirect($canonicalPath);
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
    $slug = hc_city_slug((string)$r['title'], $r['city'] ?? 'Hingoli', 'property');
    $canonicalPath = "/property/{$slug}-{$id}";
    hc_ensure_canonical_redirect($canonicalPath);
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
