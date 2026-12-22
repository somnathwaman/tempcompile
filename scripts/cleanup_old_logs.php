<?php
/**
 * Safe retention cleanup for unbounded event/log tables in hingoliconnect_v1 ONLY.
 * Dry-run by default. Pass --execute to actually delete rows older than --days (default 180).
 *
 * Usage:
 *   sudo -n php scripts/cleanup_old_logs.php              # dry run
 *   sudo -n php scripts/cleanup_old_logs.php --execute    # delete >180d
 *   sudo -n php scripts/cleanup_old_logs.php --execute --days=90
 */

if (PHP_SAPI !== 'cli') {
    fwrite(STDERR, "CLI only.\n");
    exit(1);
}

$execute = in_array('--execute', $argv, true);
$days = 180;
foreach ($argv as $arg) {
    if (str_starts_with($arg, '--days=')) {
        $days = max(30, (int)substr($arg, 7));
    }
}

$cfg = require '/var/www/hingoliconnect/secrets.php';
$dbName = $cfg['db_name'] ?? '';
if ($dbName !== 'hingoliconnect_v1') {
    fwrite(STDERR, "Refusing to run on unexpected DB: {$dbName}\n");
    exit(1);
}

$pdo = new PDO(
    'mysql:host=' . ($cfg['db_host'] ?? '127.0.0.1') . ';port=' . ($cfg['db_port'] ?? 29333) . ';dbname=' . $dbName . ';charset=utf8mb4',
    $cfg['db_user'] ?? '',
    $cfg['db_pass'] ?? '',
    [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION]
);

$targets = [
    'search_logs' => 'created_at',
    'popup_ad_events' => 'created_at',
    'marketing_link_clicks' => 'clicked_at',
    'otp_send_logs' => 'sent_at',
    'webrtc_calls' => 'created_at',
    'reel_views' => 'watched_at',
];

$mode = $execute ? 'EXECUTE' : 'DRY-RUN';
echo "=== hingoliconnect_v1 log cleanup ({$mode}, older than {$days} days) ===\n";

foreach ($targets as $table => $col) {
    $countStmt = $pdo->prepare("SELECT COUNT(*) FROM `{$table}` WHERE `{$col}` < DATE_SUB(NOW(), INTERVAL ? DAY)");
    $countStmt->execute([$days]);
    $count = (int)$countStmt->fetchColumn();
    if ($execute && $count > 0) {
        $delStmt = $pdo->prepare("DELETE FROM `{$table}` WHERE `{$col}` < DATE_SUB(NOW(), INTERVAL ? DAY) LIMIT 5000");
        $delStmt->execute([$days]);
        echo sprintf("%-24s deleted=%d (matched=%d)\n", $table, $delStmt->rowCount(), $count);
    } else {
        echo sprintf("%-24s would_delete=%d\n", $table, $count);
    }
}
