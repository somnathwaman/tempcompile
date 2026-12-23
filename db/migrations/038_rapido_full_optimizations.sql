-- Migration 038: Coupons, Demand Logs, Scheduled Rides & Wave Dispatch
-- Database: hingoliconnect_v1 ONLY

CREATE TABLE IF NOT EXISTS ride_coupons (
    code VARCHAR(32) PRIMARY KEY,
    title_mr VARCHAR(120) NOT NULL,
    title_en VARCHAR(120) NOT NULL,
    discount_inr DECIMAL(8,2) NOT NULL DEFAULT 10.00,
    min_fare DECIMAL(8,2) NOT NULL DEFAULT 20.00,
    max_uses_per_user TINYINT UNSIGNED NOT NULL DEFAULT 1,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    expires_at DATETIME NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ride_coupon_uses (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    coupon_code VARCHAR(32) NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    booking_id BIGINT UNSIGNED NULL,
    discount_inr DECIMAL(8,2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_rcu_user_code (user_id, coupon_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ride_demand_logs (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NULL,
    vehicle_type VARCHAR(24) NOT NULL,
    pickup_lat DECIMAL(10,7) NOT NULL,
    pickup_lng DECIMAL(10,7) NOT NULL,
    pickup_label VARCHAR(160) NULL,
    online_captains_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_rdl_created (created_at),
    KEY idx_rdl_vehicle (vehicle_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO ride_coupons (code, title_mr, title_en, discount_inr, min_fare, max_uses_per_user, is_active)
VALUES ('HINGOLI10', 'पहिल्या राईडवर ₹१० सूट', '₹10 OFF on your first ride', 10.00, 20.00, 1, 1);
