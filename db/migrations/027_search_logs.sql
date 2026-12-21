-- Migration 027: Lightweight In-App Search Logging (Demand & 0-Result Gap Analytics)
-- Stores NO personal identifiers (no IP, no user phone/name).

CREATE TABLE IF NOT EXISTS `search_logs` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `scope` VARCHAR(32) NOT NULL,            -- listings | businesses | products | real_estate | sell_old
  `query_norm` VARCHAR(120) NOT NULL,      -- lowercase trimmed normalized query
  `query_raw` VARCHAR(160) NOT NULL,
  `result_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `city` VARCHAR(60) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_sl_created` (`created_at`),
  KEY `idx_sl_scope_query` (`scope`, `query_norm`),
  KEY `idx_sl_zero_results` (`result_count`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
