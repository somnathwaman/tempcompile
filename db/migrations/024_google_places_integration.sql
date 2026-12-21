-- Migration 024: Google Places (New) mapping for Hingoli Connect listings
-- Stores permanent google_place_id + backup original_image_url + photo references & attributions.
-- Live photo bytes are NEVER permanently stored on disk (served dynamically via /api/v1/place_photo.php).

CREATE TABLE IF NOT EXISTS `listing_google_places` (
  `listing_id` INT UNSIGNED NOT NULL,
  `google_place_id` VARCHAR(255) DEFAULT NULL,
  `matched_name` VARCHAR(255) DEFAULT NULL,
  `matched_address` VARCHAR(512) DEFAULT NULL,
  `matched_lat` DECIMAL(10,7) DEFAULT NULL,
  `matched_lng` DECIMAL(10,7) DEFAULT NULL,
  `distance_km` DECIMAL(8,2) DEFAULT NULL,
  `match_score` DECIMAL(5,3) DEFAULT NULL,
  `photo_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `photo_refs_json` MEDIUMTEXT DEFAULT NULL,
  `attributions_json` MEDIUMTEXT DEFAULT NULL,
  `original_image_url` TEXT DEFAULT NULL,
  `bucket` VARCHAR(32) DEFAULT NULL,
  `match_status` ENUM('matched','applied','rejected','no_match','error') NOT NULL DEFAULT 'no_match',
  `match_notes` VARCHAR(255) DEFAULT NULL,
  `refs_fetched_at` DATETIME DEFAULT NULL,
  `applied_at` DATETIME DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`listing_id`),
  KEY `idx_gp_status` (`match_status`),
  KEY `idx_gp_place_id` (`google_place_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
