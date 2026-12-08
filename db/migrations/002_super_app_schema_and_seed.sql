-- Hingoli Connect Super App Migration & Seed Data for hingoliconnect_v1

CREATE TABLE IF NOT EXISTS `city_notices` (
  `notice_id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `category` enum('mandi','traffic','alert','utility','helpline') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'alert',
  `title` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `title_mr` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `subtitle` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `body` text COLLATE utf8mb4_unicode_ci,
  `contact_number` varchar(40) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `badge_text` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `is_pinned` tinyint(1) NOT NULL DEFAULT '0',
  `is_active` tinyint(1) NOT NULL DEFAULT '1',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`notice_id`),
  KEY `idx_notices_cat_active` (`category`,`is_active`,`is_pinned`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `civic_complaints` (
  `complaint_id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned DEFAULT NULL,
  `category` varchar(80) COLLATE utf8mb4_unicode_ci NOT NULL,
  `title` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `locality` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `status` enum('submitted','in_progress','resolved') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'submitted',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`complaint_id`),
  KEY `idx_complaints_status` (`status`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `b2b_requirements` (
  `requirement_id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned DEFAULT NULL,
  `category_name` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `title` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `quantity_text` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `budget_text` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `locality` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `contact_phone` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` enum('open','quoted','closed') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'open',
  `quotes_count` int unsigned NOT NULL DEFAULT '0',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`requirement_id`),
  KEY `idx_b2b_status` (`status`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `service_bookings` (
  `booking_id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned DEFAULT NULL,
  `listing_id` bigint unsigned DEFAULT NULL,
  `listing_title` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `booking_type` enum('service','doctor','transport','quote') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'service',
  `selected_items` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `scheduled_date` varchar(60) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `time_slot` varchar(60) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `pickup_location` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `drop_location` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `vehicle_type` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `estimated_amount` decimal(10,2) NOT NULL DEFAULT '0.00',
  `payment_mode` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'pay_after_service',
  `status` enum('pending','confirmed','completed','cancelled') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'confirmed',
  `notes` text COLLATE utf8mb4_unicode_ci,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`booking_id`),
  KEY `idx_bookings_user` (`user_id`,`created_at`),
  KEY `idx_bookings_type` (`booking_type`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
