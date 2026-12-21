#!/usr/bin/env bash
# Hingoli Connect — Lightweight 2-minute offer & ringing call expiry worker
# Moves table-wide UPDATE expiry out of driver poll requests.
# Scope: hingoliconnect_v1 ONLY.
set -euo pipefail

exec 9>/tmp/hc_expire_offers.lock
flock -n 9 || exit 0

php8.3 -r '
$s = require "/var/www/hingoliconnect/secrets.php";
$pdo = new PDO(
    "mysql:host=" . ($s["db_host"] ?? "127.0.0.1") . ";port=" . ($s["db_port"] ?? 29333) . ";dbname=hingoliconnect_v1;charset=utf8mb4",
    $s["db_user"] ?? "",
    $s["db_pass"] ?? "",
    [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION, PDO::ATTR_TIMEOUT => 3]
);
$pdo->exec("
    UPDATE service_bookings
       SET status = \"expired\"
     WHERE booking_type = \"transport\"
       AND assigned_partner_id IS NULL
       AND status IN (\"pending\", \"confirmed\")
       AND offer_expires_at IS NOT NULL
       AND offer_expires_at < NOW()
");
$pdo->exec("
    UPDATE webrtc_calls
       SET status = \"missed\", ended_at = NOW()
     WHERE status = \"ringing\"
       AND created_at < NOW() - INTERVAL 90 SECOND
");
'
