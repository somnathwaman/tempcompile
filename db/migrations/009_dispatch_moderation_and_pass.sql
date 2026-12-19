-- Migration 009: Real Captain Dispatch (1 km radius, 4-digit Ride PIN, Live GPS),
-- Daily ₹20 Captain Pass (disabled by default via app_config for free New Year launch),
-- and Partner Moderation / Verification Queue (all updates require admin review).
-- Strictly scoped to hingoliconnect_v1.

-- 1. Feature flags in app_config (₹20/day pass DISABLED by default for free launch)
INSERT INTO app_config (config_key, config_value, description)
VALUES
    ('captain_daily_pass_enabled', 'false', 'Enable ₹20/day pass requirement for Auto/Cab/Tempo captains to go online'),
    ('captain_daily_pass_amount_inr', '20', 'Daily pass amount in INR for captains when pass mode is enabled'),
    ('captain_dispatch_radius_km', '1.0', 'Dispatch radius in km for nearby ride alerts to online captains')
ON DUPLICATE KEY UPDATE
    description = VALUES(description);

-- 2. Extend service_bookings for real Auto/Cab dispatch, PIN start, and ownership
ALTER TABLE service_bookings
    MODIFY COLUMN status ENUM('pending','confirmed','accepted','in_progress','completed','cancelled') NOT NULL DEFAULT 'confirmed',
    ADD COLUMN ride_pin VARCHAR(6) NULL AFTER vehicle_type,
    ADD COLUMN assigned_partner_id BIGINT UNSIGNED NULL AFTER ride_pin,
    ADD COLUMN pickup_lat DECIMAL(10,7) NULL AFTER assigned_partner_id,
    ADD COLUMN pickup_lng DECIMAL(10,7) NULL AFTER pickup_lat,
    ADD COLUMN drop_lat DECIMAL(10,7) NULL AFTER pickup_lng,
    ADD COLUMN drop_lng DECIMAL(10,7) NULL AFTER drop_lat,
    ADD COLUMN distance_km DECIMAL(6,2) NULL AFTER drop_lng,
    ADD COLUMN ride_started_at DATETIME NULL AFTER distance_km,
    ADD COLUMN ride_completed_at DATETIME NULL AFTER ride_started_at,
    ADD INDEX idx_sb_partner_status (assigned_partner_id, status, created_at),
    ADD INDEX idx_sb_type_status (booking_type, status, created_at);

-- 3. Daily Captain Pass ledger (₹20/day when enabled via app_config)
CREATE TABLE IF NOT EXISTS partner_daily_passes (
    pass_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    partner_id BIGINT UNSIGNED NOT NULL,
    pass_date DATE NOT NULL,
    amount_inr DECIMAL(8,2) NOT NULL DEFAULT 20.00,
    payment_ref VARCHAR(120) NULL,
    status ENUM('active','pending','expired') NOT NULL DEFAULT 'active',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (pass_id),
    UNIQUE KEY uq_partner_pass_date (partner_id, pass_date),
    KEY idx_pass_status_date (status, pass_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Moderation / Verification Queue for ALL Business, Product & Service updates
CREATE TABLE IF NOT EXISTS partner_pending_edits (
    edit_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    partner_id BIGINT UNSIGNED NOT NULL,
    entity_type ENUM('product','listing','rate_card','fleet','profile') NOT NULL,
    entity_id BIGINT UNSIGNED NULL,
    action ENUM('create','update','delete') NOT NULL DEFAULT 'update',
    payload_json JSON NOT NULL,
    status ENUM('pending','approved','rejected') NOT NULL DEFAULT 'pending',
    review_note VARCHAR(255) NULL,
    reviewed_at DATETIME NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (edit_id),
    KEY idx_ppe_status_type (status, entity_type, created_at),
    KEY idx_ppe_partner_status (partner_id, status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
