-- Hingoli Connect Migration 013:
--   1. Real Estate listings table (plot, house, farm, shop x sale/rent) with pending moderation
--   2. Partner role enum extended with 'real_estate' and 'sell_old'
--   3. old_products.partner_id nullable column for Partner app 'sell_old' multi-listing owners

CREATE TABLE IF NOT EXISTS `real_estate_listings` (
    `property_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `partner_id` BIGINT UNSIGNED NULL,
    `user_id` BIGINT UNSIGNED NULL,
    `property_type` ENUM('plot','house','farm','shop') NOT NULL DEFAULT 'plot',
    `deal_type` ENUM('sale','rent') NOT NULL DEFAULT 'sale',
    `title` VARCHAR(180) NOT NULL,
    `description` TEXT NULL,
    `price` DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    `price_label` VARCHAR(60) NULL,
    `area_text` VARCHAR(80) NOT NULL DEFAULT '',
    `location` VARCHAR(180) NOT NULL DEFAULT '',
    `city` VARCHAR(80) NOT NULL DEFAULT 'Hingoli',
    `main_image_url` VARCHAR(500) NULL,
    `additional_images` JSON NULL,
    `owner_name` VARCHAR(120) NOT NULL DEFAULT 'Hingoli Owner',
    `phone` VARCHAR(20) NULL,
    `call_mode` ENUM('direct','inapp') NOT NULL DEFAULT 'direct',
    `status` ENUM('pending','active','sold','paused','rejected') NOT NULL DEFAULT 'pending',
    `is_featured` TINYINT(1) NOT NULL DEFAULT 0,
    `view_count` INT UNSIGNED NOT NULL DEFAULT 0,
    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`property_id`),
    KEY `idx_re_status_type_deal` (`status`, `property_type`, `deal_type`),
    KEY `idx_re_partner` (`partner_id`),
    KEY `idx_re_featured` (`is_featured`, `property_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE `partner_profiles`
    MODIFY `role` ENUM(
        'auto_rider','cab_rider','tempo_driver','delivery_boy',
        'travel_agency','service_provider','shop_seller','business_directory',
        'real_estate','sell_old'
    ) NOT NULL DEFAULT 'service_provider';

-- Add partner_id column to old_products for Partner 'sell_old' multi-listing owners (already applied live)
ALTER TABLE `old_products`
    ADD COLUMN `partner_id` BIGINT UNSIGNED NULL AFTER `user_id`,
    ADD KEY `idx_old_partner` (`partner_id`);
