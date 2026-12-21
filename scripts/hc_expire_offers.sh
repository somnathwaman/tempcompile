#!/usr/bin/env bash
# Hingoli Connect — Lightweight 2-minute offer & ringing call expiry worker
# Syncs expirations cleanly to both MySQL and Firebase RTDB (/hc_live/).
# Scope: hingoliconnect_v1 ONLY.
set -euo pipefail

exec 9>/tmp/hc_expire_offers.lock
flock -n 9 || exit 0

php8.3 -r '
require "/var/www/hingoliconnect/api/v1/db_connect.php";
require "/var/www/hingoliconnect/api/v1/helpers/rtdb_live.php";
$pdo = hingoli_get_pdo();

$expiredRides = $pdo->query("
    SELECT booking_id, user_id, vehicle_category
      FROM service_bookings
     WHERE booking_type = \"transport\"
       AND assigned_partner_id IS NULL
       AND status IN (\"pending\", \"confirmed\")
       AND offer_expires_at IS NOT NULL
       AND offer_expires_at < NOW()
")->fetchAll(PDO::FETCH_ASSOC);
foreach ($expiredRides as $r) {
    $bid = (int)$r["booking_id"];
    $pdo->prepare("UPDATE service_bookings SET status = \"expired\" WHERE booking_id = ?")->execute([$bid]);
    hc_rtdb_sync_ride($bid, [
        "booking_id" => $bid,
        "user_id" => (string)($r["user_id"] ?? 0),
        "assigned_partner_id" => "0",
        "status" => "expired",
    ]);
    if (!empty($r["vehicle_category"])) {
        hc_rtdb_sync_ride_offer((string)$r["vehicle_category"], $bid, null);
    }
}

$expiredCalls = $pdo->query("
    SELECT call_id, callee_type, callee_id FROM webrtc_calls
     WHERE status = \"ringing\" AND created_at < NOW() - INTERVAL 90 SECOND
")->fetchAll(PDO::FETCH_ASSOC);
foreach ($expiredCalls as $c) {
    $cid = (int)$c["call_id"];
    $pdo->prepare("UPDATE webrtc_calls SET status = \"missed\", ended_at = NOW() WHERE call_id = ?")->execute([$cid]);
    hc_rtdb_sync_call($cid, ["status" => "missed", "ended_at_ms" => (int)(microtime(true) * 1000)]);
    hc_rtdb_sync_incoming_call((string)$c["callee_type"], (int)$c["callee_id"], $cid, null);
}
'
