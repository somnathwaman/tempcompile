#!/usr/bin/env bash
# Hingoli Connect — Daily Isolated DB Backup & Maintenance
# Scope: hingoliconnect_v1 ONLY (never reads/modifies any sibling database).
# Zero hardcoded secrets: reads credentials dynamically from /var/www/hingoliconnect/secrets.php.

set -euo pipefail

BACKUP_DIR="/home/ubuntu/backups/hingoliconnect"
mkdir -p "$BACKUP_DIR"
chmod 700 "$BACKUP_DIR"

STAMP="$(date -u +%Y%m%d_%H%M%S)"
DUMP_FILE="$BACKUP_DIR/hingoliconnect_v1_${STAMP}.sql.gz"
TMP_CNF="$(mktemp /tmp/hc_mycnf_XXXXXX)"
chmod 600 "$TMP_CNF"
trap 'rm -f "$TMP_CNF"' EXIT

php8.3 -r '
$s = require "/var/www/hingoliconnect/secrets.php";
$host = $s["db_host"] ?? "127.0.0.1";
$port = $s["db_port"] ?? 29333;
$user = $s["db_user"] ?? "";
$pass = str_replace(["\\", "\""], ["\\\\", "\\\""], (string)($s["db_pass"] ?? ""));
echo "[client]\nhost={$host}\nport={$port}\nuser={$user}\npassword=\"{$pass}\"\n";
' > "$TMP_CNF"

# 1. Backup hingoliconnect_v1 only (single-transaction avoids locking production MySQL)
mysqldump --defaults-extra-file="$TMP_CNF" \
  --single-transaction --quick --routines --triggers \
  --default-character-set=utf8mb4 \
  hingoliconnect_v1 | gzip -9 > "$DUMP_FILE"

chmod 600 "$DUMP_FILE"

# Keep last 7 daily backups
find "$BACKUP_DIR" -name 'hingoliconnect_v1_*.sql.gz' -type f -mtime +7 -delete

# 2. Prune high-churn logs/ephemeral signaling & refresh category counts
mysql --defaults-extra-file="$TMP_CNF" hingoliconnect_v1 <<'SQL'
-- Ephemeral auth / signaling cleanup
DELETE FROM otp_verifications WHERE created_at < NOW() - INTERVAL 1 DAY;
DELETE FROM otp_send_logs WHERE sent_at < NOW() - INTERVAL 30 DAY;
DELETE FROM webrtc_ice_candidates WHERE created_at < NOW() - INTERVAL 24 HOUR;
UPDATE webrtc_calls
   SET status = 'missed', ended_at = NOW()
 WHERE status = 'ringing' AND created_at < NOW() - INTERVAL 5 MINUTE;
-- Scrub bulky MEDIUMTEXT SDP blobs after 7 days; delete old call records after 90 days
UPDATE webrtc_calls
   SET sdp_offer = NULL, sdp_answer = NULL
 WHERE status IN ('ended','rejected','missed')
   AND created_at < NOW() - INTERVAL 7 DAY
   AND (sdp_offer IS NOT NULL OR sdp_answer IS NOT NULL);
DELETE FROM webrtc_calls WHERE created_at < NOW() - INTERVAL 90 DAY;

-- Dispatch / telemetry / notification retention
DELETE FROM ride_offer_dismissals WHERE dismissed_at < NOW() - INTERVAL 7 DAY;
DELETE FROM delivery_offer_dismissals WHERE dismissed_at < NOW() - INTERVAL 7 DAY;
DELETE FROM user_notifications WHERE created_at < NOW() - INTERVAL 90 DAY;
DELETE FROM notification_logs WHERE created_at < NOW() - INTERVAL 60 DAY;
DELETE FROM popup_ad_events WHERE created_at < NOW() - INTERVAL 90 DAY;
DELETE FROM reel_views WHERE watched_at < NOW() - INTERVAL 90 DAY;

-- Stale partner FCM device tokens untouched for 180+ days
DELETE FROM partner_fcm_tokens WHERE updated_at < NOW() - INTERVAL 180 DAY;

-- Refresh active category listing counts
UPDATE categories c
LEFT JOIN (
    SELECT cat_id, COUNT(DISTINCT listing_id) AS cnt
    FROM (
        SELECT category_id AS cat_id, listing_id FROM listings WHERE status = 'active' AND category_id IS NOT NULL
        UNION ALL
        SELECT subcategory_id AS cat_id, listing_id FROM listings WHERE status = 'active' AND subcategory_id IS NOT NULL
    ) u
    GROUP BY cat_id
) agg ON agg.cat_id = c.category_id
SET c.listing_count = COALESCE(agg.cnt, 0);
SQL

echo "[$(date -u +%FT%TZ)] OK backup=$DUMP_FILE size=$(stat -c%s "$DUMP_FILE")B"

# 3. Prune stale /hc_live/ RTDB ephemeral nodes (ended calls >2h, idle captains >1h, completed rides >24h)
php8.3 -r '
require "/var/www/hingoliconnect/api/v1/db_connect.php";
require "/var/www/hingoliconnect/api/v1/helpers/rtdb_live.php";
$tok = hc_rtdb_access_token();
if (!$tok) exit(0);
$base = hc_rtdb_base_url();
$nowMs = (int)(microtime(true) * 1000);
$rules = [
    "hc_live/calls" => 2 * 3600 * 1000,
    "hc_live/captains" => 3600 * 1000,
    "hc_live/rides" => 24 * 3600 * 1000,
    "hc_live/delivery_offers" => 2 * 3600 * 1000,
    "hc_live/chats" => 30 * 24 * 3600 * 1000,
];
foreach ($rules as $path => $maxAgeMs) {
    $ch = curl_init("$base/$path.json");
    curl_setopt_array($ch, [CURLOPT_RETURNTRANSFER=>true, CURLOPT_TIMEOUT=>8, CURLOPT_HTTPHEADER=>["Authorization: Bearer $tok"]]);
    $raw = curl_exec($ch);
    curl_close($ch);
    $map = json_decode((string)$raw, true);
    if (!is_array($map)) continue;
    foreach ($map as $k => $node) {
        $upd = (int)($node["updated_at"] ?? ($node["meta"]["updated_at"] ?? 0));
        if ($upd > 0 && ($nowMs - $upd) > $maxAgeMs) {
            hc_rtdb_request("DELETE", "$path/$k");
        }
    }
}
echo "[RTDB] cleanup OK\n";
' || true
