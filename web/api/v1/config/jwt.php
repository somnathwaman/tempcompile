<?php
declare(strict_types=1);

require_once dirname(__DIR__) . '/db_connect.php';

$secrets = hingoli_load_raw_secrets();

define('JWT_SECRET', getenv('HINGOLICONNECT_JWT_SECRET') ?: ($secrets['jwt_secret'] ?? hash('sha256', __DIR__ . ($secrets['db_pass'] ?? 'hingoli-connect-dev'))));
define('JWT_ALGORITHM', 'HS256');
define('JWT_ACCESS_EXPIRY', 86400 * 30);
define('JWT_REFRESH_EXPIRY', 86400 * 90);
define('JWT_ISSUER', 'hingoliconnect-api-v1');
define('CORS_ORIGIN', '*');
