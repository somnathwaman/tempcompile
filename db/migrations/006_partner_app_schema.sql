-- Hingoli Connect Partner (com.hellohingoli.app) Schema Migration
-- Target Database: hingoliconnect_v1 ONLY (100% additive, safe to re-run)

CREATE TABLE IF NOT EXISTS `partner_profiles` (
    `partner_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT UNSIGNED NULL,
    `phone` VARCHAR(20) NOT NULL,
    `name` VARCHAR(120) NOT NULL DEFAULT 'Hingoli Partner',
    `role` ENUM('captain_auto', 'captain_cab', 'captain_tempo', 'service', 'shop', 'business') NOT NULL DEFAULT 'service',
    `secondary_roles` VARCHAR(120) NULL,
    `business_name` VARCHAR(160) NULL,
    `address` VARCHAR(255) NULL,
    `city` VARCHAR(80) NOT NULL DEFAULT 'Hingoli',
    `vehicle_type` VARCHAR(80) NULL,
    `vehicle_number` VARCHAR(40) NULL,
    `upi_id` VARCHAR(120) NULL,
    `linked_listing_id` BIGINT UNSIGNED NULL,
    `is_online` TINYINT(1) NOT NULL DEFAULT 1,
    `last_lat` DECIMAL(10,7) NULL DEFAULT 19.7157000,
    `last_lng` DECIMAL(10,7) NULL DEFAULT 77.1494000,
    `last_loc_at` DATETIME NULL,
    `kyc_status` ENUM('pending', 'verified', 'rejected') NOT NULL DEFAULT 'pending',
    `kyc_doc_ref` VARCHAR(180) NULL,
    `rating` DECIMAL(3,2) NOT NULL DEFAULT 4.80,
    `total_jobs` INT UNSIGNED NOT NULL DEFAULT 0,
    `total_earnings` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    `fcm_token` VARCHAR(255) NULL,
    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`partner_id`),
    UNIQUE KEY `uk_partner_phone` (`phone`),
    KEY `idx_partner_role_online` (`role`, `is_online`),
    KEY `idx_partner_listing` (`linked_listing_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `partner_fleet_vehicles` (
    `vehicle_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `partner_id` BIGINT UNSIGNED NOT NULL,
    `listing_id` BIGINT UNSIGNED NULL,
    `vehicle_name` VARCHAR(100) NOT NULL,
    `seats_or_capacity` VARCHAR(60) NOT NULL DEFAULT '5 Seater',
    `is_tempo` TINYINT(1) NOT NULL DEFAULT 0,
    `non_ac_rate_per_km` INT NULL,
    `ac_rate_per_km` INT NOT NULL DEFAULT 12,
    `min_km_per_day` INT NOT NULL DEFAULT 300,
    `flat_price_label` VARCHAR(40) NULL,
    `is_available` TINYINT(1) NOT NULL DEFAULT 1,
    `image_url` VARCHAR(500) NULL,
    `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`vehicle_id`),
    UNIQUE KEY `uk_partner_vehicle` (`partner_id`, `vehicle_name`),
    KEY `idx_fleet_available` (`is_tempo`, `is_available`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `partner_payouts` (
    `payout_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `partner_id` BIGINT UNSIGNED NOT NULL,
    `reference_type` ENUM('ride', 'booking', 'order', 'adjustment') NOT NULL DEFAULT 'booking',
    `reference_id` BIGINT UNSIGNED NULL,
    `title` VARCHAR(180) NOT NULL,
    `amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    `status` ENUM('completed', 'pending') NOT NULL DEFAULT 'completed',
    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`payout_id`),
    KEY `idx_payout_partner_date` (`partner_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed initial partner profiles across roles (idempotent)
INSERT IGNORE INTO `partner_profiles`
    (`phone`, `name`, `role`, `secondary_roles`, `business_name`, `address`, `vehicle_type`, `vehicle_number`, `linked_listing_id`, `is_online`, `last_lat`, `last_lng`, `kyc_status`, `rating`, `total_jobs`, `total_earnings`)
VALUES
    ('9595340263', 'Tuljai Tours & Travels', 'business', 'captain_cab', 'Tuljai Tours & Travels', 'Shree Nagar, Hingoli 431513', 'Ertiga / Dzire / Carens', 'MH-38-A-1001', 2150721, 1, 19.7172000, 77.1489000, 'verified', 5.00, 44, 28500.00),
    ('9000000001', 'Ramesh Auto Captain', 'captain_auto', NULL, 'Gandhi Chowk Auto Stand', 'Gandhi Chowk, Hingoli', 'Auto Rickshaw', 'MH-38-T-2214', NULL, 1, 19.7158000, 77.1496000, 'verified', 4.90, 118, 16420.00),
    ('9000000002', 'Suresh City Cab', 'captain_cab', NULL, 'Hingoli Cab Service', 'Station Road, Hingoli', 'Swift Dzire AC', 'MH-38-C-4410', NULL, 1, 19.7131000, 77.1509000, 'verified', 4.85, 62, 24100.00),
    ('9000000003', 'Balaji Tempo Transport', 'captain_tempo', 'business', 'Balaji Goods & Tempo Transport', 'Market Yard Road, Hingoli', 'Tata Ace / Bolero Pik-Up', 'MH-38-G-7812', 2150724, 1, 19.7234000, 77.1432000, 'verified', 4.80, 142, 39200.00),
    ('9000000004', 'Shree Ganesh Electricals', 'service', NULL, 'Shree Ganesh Electrician & AC', 'Jawahar Nagar, Hingoli', NULL, NULL, NULL, 1, 19.7165000, 77.1458000, 'verified', 4.90, 75, 19800.00),
    ('9000000005', 'Hingoli Bazaar Supermart', 'shop', NULL, 'Hingoli Bazaar Store', 'APMC Road, Hingoli', NULL, NULL, 2150720, 1, 19.7221000, 77.1445000, 'verified', 4.85, 160, 48950.00);

-- Seed initial fleet vehicles for Tuljai Tours (partner_id lookup)
INSERT IGNORE INTO `partner_fleet_vehicles`
    (`partner_id`, `listing_id`, `vehicle_name`, `seats_or_capacity`, `is_tempo`, `non_ac_rate_per_km`, `ac_rate_per_km`, `min_km_per_day`, `flat_price_label`, `is_available`, `image_url`)
SELECT p.partner_id, 2150721, v.vehicle_name, v.seats, v.is_tempo, v.non_ac, v.ac, v.min_km, v.flat_lbl, 1, v.img_url
FROM `partner_profiles` p
JOIN (
    SELECT 'SWIFT DZIRE' AS vehicle_name, '5 Seater' AS seats, 0 AS is_tempo, 11 AS non_ac, 12 AS ac, 300 AS min_km, NULL AS flat_lbl, 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/car_dzire.png' AS img_url
    UNION ALL SELECT 'ERTIGA', '7 Seater', 0, 13, 14, 300, NULL, 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/car_ertiga.png'
    UNION ALL SELECT 'KIA CARENS', '7 Seater', 0, 15, 16, 300, NULL, 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/car_carens.png'
    UNION ALL SELECT 'SCORPIO', '7 Seater', 0, 15, 16, 300, NULL, 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/car_scorpio.png'
    UNION ALL SELECT 'FORCE CRUISER', '12 Seater', 0, 17, 18, 300, NULL, 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/car_cruiser.png'
    UNION ALL SELECT 'TEMPO TRAVELLER', '20 Seater', 0, 25, 27, 300, NULL, 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/car_traveller.png'
    UNION ALL SELECT 'FORCE URBANIA', '17 Seater', 0, NULL, 37, 300, NULL, 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/car_urbania.png'
) v
WHERE p.phone = '9595340263';

INSERT IGNORE INTO `partner_fleet_vehicles`
    (`partner_id`, `listing_id`, `vehicle_name`, `seats_or_capacity`, `is_tempo`, `non_ac_rate_per_km`, `ac_rate_per_km`, `min_km_per_day`, `flat_price_label`, `is_available`, `image_url`)
SELECT p.partner_id, 2150724, v.vehicle_name, v.seats, v.is_tempo, NULL, v.ac, 100, v.flat_lbl, 1, v.img_url
FROM `partner_profiles` p
JOIN (
    SELECT 'Tata Ace (Chhota Hathi)' AS vehicle_name, '750 kg • Mini Truck' AS seats, 1 AS is_tempo, 18 AS ac, '₹250+' AS flat_lbl, 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/tempo_ace.png' AS img_url
    UNION ALL SELECT 'Bolero Pik-Up', '1,500 kg • Heavy', 1, 22, '₹450+', 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/tempo_pickup.png'
    UNION ALL SELECT 'Eicher Container', '3,000 kg • Container', 1, 32, '₹900+', 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/tempo_eicher.png'
    UNION ALL SELECT 'Cargo Loading Auto', '500 kg • City Cargo', 1, 14, '₹180+', 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/tempo_cargo_auto.png'
) v
WHERE p.phone = '9000000003';
