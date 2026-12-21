<?php
declare(strict_types=1);

/**
 * CLI helper: Create and inspect trackable marketing Play Store links.
 *
 * Usage:
 *   sudo php scripts/marketing_links.php list
 *   sudo php scripts/marketing_links.php create raju "Raju Field Team" connect
 *   sudo php scripts/marketing_links.php create p-vijay "Vijay Partner Team" partner
 */

if (PHP_SAPI !== 'cli') {
    fwrite(STDERR, "CLI only\n");
    exit(1);
}

$config = require '/var/www/hingoliconnect/secrets.php';
$pdo = new PDO(
    sprintf('mysql:host=%s;port=%d;dbname=%s;charset=utf8mb4', $config['db_host'], $config['db_port'], $config['db_name']),
    $config['db_user'],
    $config['db_pass'],
    [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION]
);

$cmd = $argv[1] ?? 'list';

if ($cmd === 'create') {
    $slug = strtolower(trim((string)($argv[2] ?? '')));
    $label = trim((string)($argv[3] ?? $slug));
    $target = (($argv[4] ?? 'connect') === 'partner') ? 'partner' : 'connect';
    if (!preg_match('/^[a-z0-9][a-z0-9_-]{1,49}$/', $slug)) {
        fwrite(STDERR, "Invalid slug (2-50 chars: a-z, 0-9, -, _)\n");
        exit(1);
    }
    $pdo->prepare("
        INSERT INTO marketing_links (slug, label, target_app, utm_source, utm_medium, utm_campaign)
        VALUES (?, ?, ?, 'hc_marketing', 'referral', ?)
        ON DUPLICATE KEY UPDATE label = VALUES(label), target_app = VALUES(target_app), is_active = 1
    ")->execute([$slug, $label, $target, $slug]);
    echo "READY: https://hingoliconnect.in/r/{$slug} ({$target} — {$label})\n";
    exit(0);
}

$rows = $pdo->query("
    SELECT slug, target_app, click_count, unique_click_count, bot_click_count, install_count, label,
           (SELECT COUNT(*) FROM marketing_link_clicks c WHERE c.link_id = ml.id AND c.is_bot = 0 AND c.click_date = CURDATE()) AS today_clicks
    FROM marketing_links ml
    ORDER BY click_count DESC, id ASC
")->fetchAll(PDO::FETCH_ASSOC);

printf("%-18s %-8s %7s %7s %7s %8s %5s  %s\n", 'SLUG', 'APP', 'CLICKS', 'UNIQUE', 'TODAY', 'INSTALLS', 'BOTS', 'URL');
echo str_repeat('-', 110) . "\n";
foreach ($rows as $r) {
    printf(
        "%-18s %-8s %7d %7d %7d %8d %5d  https://hingoliconnect.in/r/%s\n",
        $r['slug'], $r['target_app'], $r['click_count'], $r['unique_click_count'],
        $r['today_clicks'], $r['install_count'], $r['bot_click_count'], $r['slug']
    );
}
