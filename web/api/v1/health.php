<?php
/**
 * Hingoli Connect - API v1 Health Check
 * Endpoint: https://mpscabhyas.in/hingoliconnect/api/v1/health.php
 */

declare(strict_types=1);

error_reporting(E_ALL);
ini_set('display_errors', '0');

header('Content-Type: application/json; charset=UTF-8');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type, Authorization, X-App-Version');

if (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'OPTIONS') {
    http_response_code(200);
    exit();
}

require_once __DIR__ . '/db_connect.php';

$cfg = hingoli_load_config();
$dbConnected = false;
$activeDb = null;
$tableCount = null;
$dbError = null;

try {
    $pdo = hingoli_get_pdo();
    $activeDb = $pdo->query('SELECT DATABASE()')->fetchColumn();
    $tableCount = (int) $pdo->query('SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE()')->fetchColumn();
    $dbConnected = ($activeDb === $cfg['db_name']);
} catch (Throwable $e) {
    $dbError = 'Database connectivity check failed';
    error_log('Hingoli Connect health DB error: ' . $e->getMessage());
}

$statusCode = $dbConnected ? 200 : 503;
http_response_code($statusCode);

$payload = [
    'app'            => 'Hingoli Connect',
    'status'         => $dbConnected ? 'ok' : 'degraded',
    'success'        => $dbConnected,
    'service'        => 'hingoliconnect-api-v1',
    'php_version'    => PHP_VERSION,
    'target_db'      => $cfg['db_name'],
    'db_connected'   => $dbConnected,
    'active_db'      => $activeDb,
    'table_count'    => $tableCount,
    'secrets_loaded' => $cfg['secrets_loaded'],
    'timestamp'      => time(),
];

if ($dbError !== null) {
    $payload['error'] = $dbError;
}

echo json_encode($payload, JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT);
