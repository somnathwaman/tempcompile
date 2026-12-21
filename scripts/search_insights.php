<?php
declare(strict_types=1);

/**
 * CLI report: Top in-app searches and 0-result demand gaps in Hingoli Connect.
 *
 * Usage:
 *   sudo php scripts/search_insights.php [days=30]
 */

if (PHP_SAPI !== 'cli') {
    fwrite(STDERR, "CLI only\n");
    exit(1);
}

$days = isset($argv[1]) ? max(1, (int)$argv[1]) : 30;
$c = require '/var/www/hingoliconnect/secrets.php';
$pdo = new PDO(
    sprintf('mysql:host=%s;port=%d;dbname=%s;charset=utf8mb4', $c['db_host'], $c['db_port'], $c['db_name']),
    $c['db_user'],
    $c['db_pass'],
    [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION]
);

echo "=== TOP SEARCHED TERMS (last {$days} days) ===\n";
$stmt = $pdo->prepare("
    SELECT scope, query_norm, COUNT(*) AS hits, ROUND(AVG(result_count), 1) AS avg_results, MAX(created_at) AS last_at
    FROM search_logs
    WHERE created_at >= DATE_SUB(NOW(), INTERVAL ? DAY)
    GROUP BY scope, query_norm
    ORDER BY hits DESC, last_at DESC
    LIMIT 40
");
$stmt->execute([$days]);
$rows = $stmt->fetchAll(PDO::FETCH_ASSOC);
if (!$rows) {
    echo "(No searches logged yet)\n";
} else {
    foreach ($rows as $r) {
        printf("%5d  [%-11s]  avg=%-5s  %s\n", $r['hits'], $r['scope'], $r['avg_results'], $r['query_norm']);
    }
}

echo "\n=== ZERO-RESULT DEMAND GAPS (what users searched that we don't have!) ===\n";
$stmt2 = $pdo->prepare("
    SELECT scope, query_norm, COUNT(*) AS hits, MAX(created_at) AS last_at
    FROM search_logs
    WHERE result_count = 0 AND created_at >= DATE_SUB(NOW(), INTERVAL ? DAY)
    GROUP BY scope, query_norm
    ORDER BY hits DESC, last_at DESC
    LIMIT 30
");
$stmt2->execute([$days]);
$gaps = $stmt2->fetchAll(PDO::FETCH_ASSOC);
if (!$gaps) {
    echo "(No 0-result searches yet)\n";
} else {
    foreach ($gaps as $r) {
        printf("%5d  [%-11s]  %s\n", $r['hits'], $r['scope'], $r['query_norm']);
    }
}
