-- Hingoli Connect Database Optimization & Cross-App Sync Indexes
-- Target Database: hingoliconnect_v1 ONLY

-- 1. Drop redundant duplicate indexes left over from TiDB migration
DROP INDEX `idx_tidb_unnamed_2` ON `listings`;
DROP INDEX `idx_tidb_unnamed_4` ON `orders`;

-- 2. Add high-value composite indexes for Partner <-> Main App queries
CREATE INDEX `idx_bookings_listing_status` ON `service_bookings` (`listing_id`, `status`);
CREATE INDEX `idx_bookings_status_created` ON `service_bookings` (`status`, `created_at`);
CREATE INDEX `idx_shop_cat_active` ON `shop_products` (`shop_category_id`, `is_active`);
CREATE INDEX `idx_enquiries_listing_created` ON `enquiries` (`listing_id`, `created_at`);
CREATE INDEX `idx_reviews_listing_created_resp` ON `reviews` (`listing_id`, `created_at`);
CREATE INDEX `idx_fleet_listing_avail` ON `partner_fleet_vehicles` (`listing_id`, `is_available`);
CREATE INDEX `idx_listings_owner_type_status` ON `listings` (`user_id`, `listing_type`, `status`);

-- 3. Analyze core hot tables so MySQL 8 query optimizer picks new indexes immediately
ANALYZE TABLE `listings`, `business_listings`, `services_listings`, `job_listings`, `shop_products`, `service_bookings`, `orders`, `enquiries`, `reviews`, `partner_profiles`, `partner_fleet_vehicles`, `partner_payouts`;
