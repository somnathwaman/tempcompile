<?php
declare(strict_types=1);

/**
 * Load raw Hingoli Connect runtime secrets array from /var/www/hingoliconnect/secrets.php.
 */
function hingoli_load_raw_secrets(): array {
    static $cached = null;
    if ($cached !== null) {
        return $cached;
    }

    $secretsPath = dirname(__DIR__, 2) . '/secrets.php';
    $fileCfg = is_file($secretsPath) ? (require $secretsPath) : [];
    $cached = is_array($fileCfg) ? $fileCfg : [];
    return $cached;
}

/**
 * Load Hingoli Connect database credentials from environment or /var/www/hingoliconnect/secrets.php.
 */
function hingoli_load_config(): array {
    $secretsPath = dirname(__DIR__, 2) . '/secrets.php';
    $fileCfg = hingoli_load_raw_secrets();

    return [
        'db_host'        => getenv('HINGOLICONNECT_DB_HOST') ?: ($fileCfg['db_host'] ?? '127.0.0.1'),
        'db_port'        => getenv('HINGOLICONNECT_DB_PORT') ?: ($fileCfg['db_port'] ?? '29333'),
        'db_name'        => getenv('HINGOLICONNECT_DB_NAME') ?: ($fileCfg['db_name'] ?? 'hingoliconnect_v1'),
        'db_user'        => getenv('HINGOLICONNECT_DB_USER') ?: ($fileCfg['db_user'] ?? 'avnadmin'),
        'db_pass'        => getenv('HINGOLICONNECT_DB_PASS') ?: ($fileCfg['db_pass'] ?? ''),
        'db_charset'     => getenv('HINGOLICONNECT_DB_CHARSET') ?: ($fileCfg['db_charset'] ?? 'utf8mb4'),
        'secrets_loaded' => is_file($secretsPath),
    ];
}

/**
 * Create or reuse a PDO connection to hingoliconnect_v1.
 */
function hingoli_get_pdo(): PDO {
    static $pdo = null;
    if ($pdo instanceof PDO) {
        return $pdo;
    }

    $cfg = hingoli_load_config();
    $dsn = sprintf(
        'mysql:host=%s;port=%s;dbname=%s;charset=%s',
        $cfg['db_host'],
        $cfg['db_port'],
        $cfg['db_name'],
        $cfg['db_charset']
    );

    $pdo = new PDO($dsn, $cfg['db_user'], $cfg['db_pass'], [
        PDO::ATTR_ERRMODE            => PDO::ERRMODE_EXCEPTION,
        PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
        PDO::ATTR_EMULATE_PREPARES   => false,
        PDO::ATTR_TIMEOUT            => 5,
    ]);
    $pdo->exec('SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci');

    return $pdo;
}
