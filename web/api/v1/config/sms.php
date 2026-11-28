<?php
declare(strict_types=1);

require_once dirname(__DIR__) . '/db_connect.php';

$secrets = hingoli_load_raw_secrets();

define('FIREBASE_DATABASE_URL', $secrets['firebase_database_url'] ?? 'https://hellohingoliapp-default-rtdb.asia-southeast1.firebasedatabase.app');
define('FIREBASE_API_KEY', getenv('HINGOLICONNECT_FIREBASE_API_KEY') ?: ($secrets['firebase_api_key'] ?? ''));
define('OTP_LENGTH', 6);
define('OTP_EXPIRY_MINUTES', 10);
define('OTP_MAX_ATTEMPTS', 5);
define('FAST2SMS_API_KEY', getenv('HINGOLICONNECT_FAST2SMS_API_KEY') ?: ($secrets['fast2sms_api_key'] ?? ''));
