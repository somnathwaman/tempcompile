-- Migration 017: Product verification status, category listing_count sync & app_config refresh
-- Scope: hingoliconnect_v1 ONLY (idempotent)

-- 1. Add verification_status to shop_products (checked via procedure for MySQL 8 compatibility)
SET @col_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'shop_products'
      AND COLUMN_NAME = 'verification_status'
);
SET @sql_add_col := IF(
    @col_exists = 0,
    "ALTER TABLE shop_products ADD COLUMN verification_status ENUM('pending','approved','rejected') NOT NULL DEFAULT 'approved' AFTER is_active, ADD INDEX idx_verification_status (verification_status, is_active)",
    'SELECT 1'
);
PREPARE stmt FROM @sql_add_col;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. Refresh stale app_config version keys & align call_end_hour with 10 PM message
INSERT INTO app_config (config_key, config_value, description) VALUES
('latest_version', '1.0.29', 'Latest Hingoli Connect Android version'),
('android_version', '1.0.29', 'Latest Hingoli Connect Android version'),
('min_version', '1.0.8', 'Minimum supported Hingoli Connect version'),
('android_min_version', '1.0.8', 'Minimum supported Hingoli Connect version'),
('force_update', '0', 'Disable hard force-update lock during rapid rollout'),
('call_end_hour', '22', 'End hour (24h IST) matching 10 PM message')
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value);

-- 3. Recalculate categories.listing_count from live active listings (both parent & subcategory)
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

-- 4. Prune expired OTP rows older than 1 day
DELETE FROM otp_verifications WHERE created_at < NOW() - INTERVAL 1 DAY;
