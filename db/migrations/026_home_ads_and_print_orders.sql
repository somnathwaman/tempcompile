-- Migration 026: Dynamic Home Ad Banners (above "Connect With Hingoli") + Xerox / Print Order Mini-App

-- 1. Backend-configurable print rates (editable anytime without app updates)
CREATE TABLE IF NOT EXISTS `print_rate_rules` (
  `rule_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `print_type` VARCHAR(32) NOT NULL,
  `title_mr` VARCHAR(80) NOT NULL,
  `title_en` VARCHAR(80) NOT NULL,
  `bw_rate` DECIMAL(10,2) NOT NULL DEFAULT 2.00,
  `color_rate` DECIMAL(10,2) NOT NULL DEFAULT 10.00,
  `double_side_factor` DECIMAL(5,2) NOT NULL DEFAULT 0.85,
  `paper_multipliers_json` TEXT NOT NULL,
  `sizes_json` TEXT DEFAULT NULL,
  `min_order_amount` DECIMAL(10,2) NOT NULL DEFAULT 20.00,
  `delivery_fee` DECIMAL(10,2) NOT NULL DEFAULT 20.00,
  `free_delivery_above` DECIMAL(10,2) NOT NULL DEFAULT 199.00,
  `unit_label_mr` VARCHAR(40) NOT NULL DEFAULT 'प्रति पान',
  `unit_label_en` VARCHAR(40) NOT NULL DEFAULT 'per page',
  `sort_order` INT NOT NULL DEFAULT 1,
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`rule_id`),
  UNIQUE KEY `uq_prr_type` (`print_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO `print_rate_rules`
  (`print_type`, `title_mr`, `title_en`, `bw_rate`, `color_rate`, `double_side_factor`, `paper_multipliers_json`, `sizes_json`, `min_order_amount`, `delivery_fee`, `free_delivery_above`, `unit_label_mr`, `unit_label_en`, `sort_order`)
VALUES
  ('xerox', 'झेरॉक्स कॉपी', 'Xerox Copy', 2.00, 8.00, 0.85,
   '{"normal":1.0,"bond":1.5,"thick":1.8}',
   '["A4","Legal","A3"]', 10.00, 20.00, 199.00, 'प्रति पान', 'per page', 1),
  ('document', 'डॉक्युमेंट प्रिंट', 'Document Print', 3.00, 12.00, 0.85,
   '{"normal":1.0,"bond":1.4,"glossy":2.0,"matte":1.8}',
   '["A4","Legal","A3"]', 15.00, 20.00, 199.00, 'प्रति पान', 'per page', 2),
  ('photo', 'फोटो प्रिंट', 'Photo Print', 15.00, 15.00, 1.00,
   '{"glossy":1.0,"matte":1.15,"silk":1.35}',
   '["4x6","5x7","A4","Passport (8 pcs)"]', 20.00, 20.00, 249.00, 'प्रति फोटो', 'per photo', 3),
  ('book', 'बुक प्रिंट', 'Book Print', 1.50, 6.00, 0.80,
   '{"normal":1.0,"bond":1.4,"matte":1.6}',
   '["A4","A5","B5"]', 40.00, 25.00, 299.00, 'प्रति पान', 'per page', 4),
  ('visiting_card', 'व्हिजिटिंग कार्ड', 'Visiting Card', 199.00, 249.00, 1.35,
   '{"matte":1.0,"glossy":1.15,"textured":1.5}',
   '["100 Cards","250 Cards","500 Cards","1000 Cards"]', 199.00, 20.00, 399.00, 'प्रति 100 कार्ड', 'per 100 cards', 5),
  ('banner', 'बॅनर / फ्लेक्स प्रिंट', 'Banner / Flex', 18.00, 18.00, 1.00,
   '{"normal_flex":1.0,"star_flex":1.65,"vinyl":2.5}',
   '["3x2 ft","4x3 ft","6x3 ft","8x4 ft","Custom"]', 90.00, 30.00, 499.00, 'प्रति चौ. फूट', 'per sq.ft', 6)
ON DUPLICATE KEY UPDATE
  `title_mr` = VALUES(`title_mr`),
  `title_en` = VALUES(`title_en`),
  `bw_rate` = VALUES(`bw_rate`),
  `color_rate` = VALUES(`color_rate`),
  `paper_multipliers_json` = VALUES(`paper_multipliers_json`),
  `sizes_json` = VALUES(`sizes_json`),
  `is_active` = 1;

-- 2. Xerox / Print Orders table
CREATE TABLE IF NOT EXISTS `print_orders` (
  `order_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` INT UNSIGNED DEFAULT NULL,
  `print_type` VARCHAR(32) NOT NULL,
  `color_mode` ENUM('bw','color') NOT NULL DEFAULT 'bw',
  `sides` ENUM('single','double') NOT NULL DEFAULT 'single',
  `paper_type` VARCHAR(40) NOT NULL DEFAULT 'normal',
  `size_label` VARCHAR(40) DEFAULT 'A4',
  `pages` INT UNSIGNED NOT NULL DEFAULT 1,
  `copies` INT UNSIGNED NOT NULL DEFAULT 1,
  `width_ft` DECIMAL(6,2) DEFAULT NULL,
  `height_ft` DECIMAL(6,2) DEFAULT NULL,
  `binding` VARCHAR(32) DEFAULT 'none',
  `file_url` VARCHAR(512) DEFAULT NULL,
  `file_name` VARCHAR(255) DEFAULT NULL,
  `file_size_kb` INT UNSIGNED DEFAULT NULL,
  `estimated_price` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `delivery_fee` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `total_price` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `customer_name` VARCHAR(120) DEFAULT NULL,
  `phone` VARCHAR(20) NOT NULL,
  `address` TEXT NOT NULL,
  `notes` TEXT DEFAULT NULL,
  `status` ENUM('pending','confirmed','printing','out_for_delivery','delivered','cancelled') NOT NULL DEFAULT 'pending',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`order_id`),
  KEY `idx_po_user` (`user_id`),
  KEY `idx_po_status` (`status`),
  KEY `idx_po_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Seed 2 dynamic dummy ad banners at placement='home_bottom' (displayed right above "हिंगोली कनेक्टशी जोडा")
-- Reuses existing `banners` table so `/prefetch` and `GET /banners?placement=home_bottom` work out of the box.
DELETE FROM `banners` WHERE `banner_id` IN (399950, 399951);
INSERT INTO `banners` (`banner_id`, `title`, `image_url`, `link_url`, `link_type`, `link_id`, `placement`, `start_date`, `end_date`, `sort_order`, `is_active`, `target_listing_type`)
VALUES
  (399950, 'Hingoli Mega Sale Ad', 'https://hingoliconnect.in/uploads/banners/hc_ad_mega_sale.png', 'market', 'screen', NULL, 'home_bottom', NOW(), NULL, 1, 1, 'all'),
  (399951, 'Online Xerox & Print Ad', 'https://hingoliconnect.in/uploads/banners/hc_ad_xerox_print.png', 'print_order', 'screen', NULL, 'home_bottom', NOW(), NULL, 2, 1, 'all');
