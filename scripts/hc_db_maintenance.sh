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

# 2. Prune expired OTPs, stuck ringing WebRTC calls, and recalculate category listing counts
mysql --defaults-extra-file="$TMP_CNF" hingoliconnect_v1 <<'SQL'
DELETE FROM otp_verifications WHERE created_at < NOW() - INTERVAL 1 DAY;
UPDATE webrtc_calls
   SET status = 'missed', ended_at = NOW()
 WHERE status = 'ringing' AND created_at < NOW() - INTERVAL 5 MINUTE;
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
