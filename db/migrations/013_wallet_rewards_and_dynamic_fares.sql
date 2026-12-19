-- Hingoli Connect Migration 013:
-- 1. Partner Wallet, Per-Ride Rewards (Rs 5 default), & Withdrawals (min Rs 100)
-- 2. Backend-Managed Dynamic Ride Fare Rules & Stop-to-Stop Fixed Fare Overrides

ALTER TABLE partner_profiles
    ADD COLUMN IF NOT EXISTS wallet_balance DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER total_earnings;

CREATE TABLE IF NOT EXISTS partner_wallet_transactions (
    tx_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    partner_id BIGINT NOT NULL,
    tx_type ENUM('reward','bonus','withdrawal','adjustment') NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    reference_id BIGINT NULL,
    description VARCHAR(255) NOT NULL DEFAULT '',
    status ENUM('completed','pending','rejected') NOT NULL DEFAULT 'completed',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_pwt_partner (partner_id, tx_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS partner_withdrawals (
    withdrawal_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    partner_id BIGINT NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    upi_id VARCHAR(120) NOT NULL DEFAULT '',
    bank_details VARCHAR(255) NOT NULL DEFAULT '',
    status ENUM('pending','paid','rejected') NOT NULL DEFAULT 'pending',
    admin_note VARCHAR(255) NULL,
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMP NULL,
    INDEX idx_pw_partner (partner_id, status),
    INDEX idx_pw_status (status, requested_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS ride_fare_rules (
    rule_id INT AUTO_INCREMENT PRIMARY KEY,
    vehicle_type VARCHAR(24) NOT NULL UNIQUE,
    base_fare DECIMAL(10,2) NOT NULL DEFAULT 25.00,
    base_distance_km DECIMAL(6,2) NOT NULL DEFAULT 1.50,
    per_km_rate DECIMAL(10,2) NOT NULL DEFAULT 12.00,
    per_min_rate DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    min_fare DECIMAL(10,2) NOT NULL DEFAULT 25.00,
    night_multiplier DECIMAL(4,2) NOT NULL DEFAULT 1.00,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO ride_fare_rules (vehicle_type, base_fare, base_distance_km, per_km_rate, per_min_rate, min_fare, night_multiplier, is_active) VALUES
('auto',  25.00, 1.50, 12.00, 0.00, 25.00, 1.00, 1),
('cab',   60.00, 2.00, 18.00, 0.00, 60.00, 1.00, 1),
('tempo', 150.00, 2.00, 30.00, 0.00, 150.00, 1.00, 1);

CREATE TABLE IF NOT EXISTS ride_stop_fares (
    override_id INT AUTO_INCREMENT PRIMARY KEY,
    vehicle_type VARCHAR(24) NOT NULL DEFAULT 'auto',
    from_label VARCHAR(120) NOT NULL,
    to_label VARCHAR(120) NOT NULL,
    from_lat DECIMAL(10,6) NOT NULL,
    from_lng DECIMAL(10,6) NOT NULL,
    to_lat DECIMAL(10,6) NOT NULL,
    to_lng DECIMAL(10,6) NOT NULL,
    radius_km DECIMAL(5,2) NOT NULL DEFAULT 0.60,
    fixed_fare DECIMAL(10,2) NOT NULL,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    notes VARCHAR(255) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_rsf_veh (vehicle_type, is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Seed 2 editable Hingoli stop-to-stop fixed fare examples (bidirectional match!)
INSERT INTO ride_stop_fares (vehicle_type, from_label, to_label, from_lat, from_lng, to_lat, to_lng, radius_km, fixed_fare, is_active, notes)
SELECT * FROM (
    SELECT 'auto', 'Hingoli Bus Stand', 'Hingoli Railway Station', 19.717300, 77.148900, 19.715200, 77.142200, 0.50, 30.00, 1, 'Example special stop-to-stop fare'
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM ride_stop_fares WHERE from_label = 'Hingoli Bus Stand' AND to_label = 'Hingoli Railway Station' AND vehicle_type = 'auto');

INSERT INTO ride_stop_fares (vehicle_type, from_label, to_label, from_lat, from_lng, to_lat, to_lng, radius_km, fixed_fare, is_active, notes)
SELECT * FROM (
    SELECT 'auto', 'Civil Hospital', 'Gandhi Chowk', 19.721500, 77.152000, 19.716800, 77.148600, 0.50, 25.00, 1, 'Example special stop-to-stop fare'
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM ride_stop_fares WHERE from_label = 'Civil Hospital' AND to_label = 'Gandhi Chowk' AND vehicle_type = 'auto');

INSERT INTO app_config (config_key, config_value) VALUES
('rider_reward_per_ride_inr', '5'),
('wallet_min_withdrawal_inr', '100')
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value);
