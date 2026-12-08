-- Migration 003: Google Play Store Account Deletion Request tracking table
CREATE TABLE IF NOT EXISTS `account_deletion_requests` (
  `request_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` INT UNSIGNED NULL,
  `phone` VARCHAR(24) NOT NULL,
  `full_name` VARCHAR(120) NULL,
  `reason` VARCHAR(255) NULL,
  `notes` TEXT NULL,
  `source` ENUM('web_form','in_app','email') NOT NULL DEFAULT 'web_form',
  `status` ENUM('pending','in_review','completed','cancelled') NOT NULL DEFAULT 'pending',
  `requested_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `processed_at` TIMESTAMP NULL DEFAULT NULL,
  PRIMARY KEY (`request_id`),
  KEY `idx_adr_phone` (`phone`),
  KEY `idx_adr_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
