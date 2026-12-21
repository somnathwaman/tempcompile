-- Migration 025: Trackable Marketing Redirect Links (Play Store Install Referrer + Click Analytics)
-- Short URL: https://hingoliconnect.in/r/<slug>
-- Passes utm_source / utm_medium / utm_campaign=<slug> directly in Google Play referrer= param.

CREATE TABLE IF NOT EXISTS `marketing_links` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `slug` VARCHAR(50) NOT NULL,
  `label` VARCHAR(160) NOT NULL DEFAULT '',
  `owner_name` VARCHAR(120) DEFAULT NULL,
  `target_app` ENUM('connect','partner') NOT NULL DEFAULT 'connect',
  `custom_url` VARCHAR(512) DEFAULT NULL,
  `utm_source` VARCHAR(64) NOT NULL DEFAULT 'hc_marketing',
  `utm_medium` VARCHAR(64) NOT NULL DEFAULT 'referral',
  `utm_campaign` VARCHAR(64) NOT NULL,
  `click_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `unique_click_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `bot_click_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `install_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `last_clicked_at` DATETIME DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_ml_slug` (`slug`),
  KEY `idx_ml_target` (`target_app`),
  KEY `idx_ml_active` (`is_active`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `marketing_link_clicks` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `link_id` INT UNSIGNED NOT NULL,
  `visitor_hash` CHAR(64) NOT NULL,
  `click_date` DATE NOT NULL,
  `is_bot` TINYINT(1) NOT NULL DEFAULT 0,
  `device_os` VARCHAR(16) NOT NULL DEFAULT 'other',
  `referrer_host` VARCHAR(128) DEFAULT NULL,
  `clicked_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_mlc_link_date` (`link_id`, `click_date`),
  KEY `idx_mlc_unique` (`link_id`, `click_date`, `visitor_hash`, `is_bot`),
  CONSTRAINT `fk_mlc_link` FOREIGN KEY (`link_id`) REFERENCES `marketing_links` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `marketing_link_installs` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `link_id` INT UNSIGNED NOT NULL,
  `device_hash` CHAR(64) NOT NULL,
  `target_app` ENUM('connect','partner') NOT NULL DEFAULT 'connect',
  `installed_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_mli_dedup` (`device_hash`, `target_app`),
  KEY `idx_mli_link` (`link_id`),
  CONSTRAINT `fk_mli_link` FOREIGN KEY (`link_id`) REFERENCES `marketing_links` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Ready-to-share starter links
INSERT IGNORE INTO `marketing_links` (`slug`, `label`, `owner_name`, `target_app`, `utm_source`, `utm_medium`, `utm_campaign`) VALUES
('team', 'Marketing Team General', 'Marketing Team', 'connect', 'hc_marketing', 'referral', 'team'),
('whatsapp', 'WhatsApp Campaigns', 'Marketing Team', 'connect', 'whatsapp', 'social', 'whatsapp'),
('instagram', 'Instagram Bio & Reels', 'Marketing Team', 'connect', 'instagram', 'social', 'instagram'),
('poster', 'Shop Posters & QR Flyers', 'Field Team', 'connect', 'offline_poster', 'qr', 'poster'),
('auto', 'Auto & Cab Stickers', 'Field Team', 'connect', 'auto_sticker', 'qr', 'auto'),
('partner-team', 'Partner App Marketing', 'Marketing Team', 'partner', 'hc_marketing', 'referral', 'partner-team');
