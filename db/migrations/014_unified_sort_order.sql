-- Hingoli Connect Migration 014:
--   Unified Backend Listing Order Management (O(log n) indexed sort_order + is_featured)
--   Allows instant manual pinning (sort_order = 1, 2, 3...) across every section
--   with clean fallback (DEFAULT 999999 -> Featured -> Most Viewed / Rating -> Newest).

ALTER TABLE `listings`
    ADD COLUMN `sort_order` INT NOT NULL DEFAULT 999999 AFTER `is_featured`,
    ADD KEY `idx_listings_order` (`listing_type`, `status`, `sort_order`, `is_featured`, `view_count`);

ALTER TABLE `real_estate_listings`
    ADD COLUMN `sort_order` INT NOT NULL DEFAULT 999999 AFTER `is_featured`,
    ADD KEY `idx_re_order` (`status`, `property_type`, `deal_type`, `sort_order`, `is_featured`, `view_count`);

ALTER TABLE `old_products`
    ADD COLUMN `sort_order` INT NOT NULL DEFAULT 999999 AFTER `is_featured`,
    ADD KEY `idx_old_order` (`status`, `sort_order`, `is_featured`, `product_id`);

ALTER TABLE `shop_products`
    MODIFY `sort_order` INT NOT NULL DEFAULT 999999,
    ADD KEY `idx_shop_order` (`is_active`, `sort_order`, `product_id`);

-- Normalize existing shop_products default 0 values so unpinned items sit below pinned items (1..N)
UPDATE `shop_products` SET `sort_order` = 999999 WHERE `sort_order` = 0;
