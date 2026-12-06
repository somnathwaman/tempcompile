-- Hingoli Connect: Monthly Subscription (₹199), Competitor Position Bid (₹99/step),
-- Old Listing Fee, and First-Listed-Upwards Ordering Migration for hingoliconnect_v1

ALTER TABLE `listings`
  ADD COLUMN `subscription_status` enum('none','active','expired') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'none',
  ADD COLUMN `subscription_fee` decimal(10,2) NOT NULL DEFAULT '199.00',
  ADD COLUMN `subscription_expires_at` timestamp NULL DEFAULT NULL,
  ADD COLUMN `bid_amount` decimal(10,2) NOT NULL DEFAULT '0.00',
  ADD COLUMN `bid_positions` int unsigned NOT NULL DEFAULT '0',
  ADD COLUMN `bid_updated_at` timestamp NULL DEFAULT NULL,
  ADD KEY `idx_listings_bid_created` (`bid_amount`,`created_at`);

ALTER TABLE `old_products`
  ADD COLUMN `listing_fee` decimal(10,2) NOT NULL DEFAULT '99.00',
  ADD COLUMN `listing_fee_status` enum('unpaid','paid','waived') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'unpaid',
  ADD COLUMN `bid_amount` decimal(10,2) NOT NULL DEFAULT '0.00',
  ADD COLUMN `bid_positions` int unsigned NOT NULL DEFAULT '0',
  ADD KEY `idx_old_products_bid_created` (`bid_amount`,`created_at`);

CREATE TABLE IF NOT EXISTS `listing_boost_orders` (
  `boost_id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned DEFAULT NULL,
  `target_type` enum('listing','old_product') COLLATE utf8mb4_unicode_ci NOT NULL,
  `target_id` bigint unsigned NOT NULL,
  `action_type` enum('subscription_199','position_bid_99','old_listing_fee') COLLATE utf8mb4_unicode_ci NOT NULL,
  `positions_up` int unsigned NOT NULL DEFAULT '0',
  `amount` decimal(10,2) NOT NULL,
  `status` enum('pending','active','expired') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'active',
  `notes` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `expires_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`boost_id`),
  KEY `idx_boost_target` (`target_type`,`target_id`,`created_at`),
  KEY `idx_boost_user` (`user_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
