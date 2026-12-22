-- Migration 032: Drop strictly redundant / zero-cardinality indexes on hingoliconnect_v1
-- Safe on MySQL 8.0 (InnoDB INPLACE metadata drop). Each dropped index is either
-- an exact leftmost prefix of an existing composite index or zero-cardinality.

-- 1. shop_products.fk_2(shop_category_id) is a leftmost prefix of idx_shop_cat_active(shop_category_id, is_active)
ALTER TABLE `shop_products` DROP INDEX `fk_2`;

-- 2. old_products.idx_old_partner(partner_id) is a leftmost prefix of idx_op_partner_status(partner_id, status)
ALTER TABLE `old_products` DROP INDEX `idx_old_partner`;

-- 3. old_products.idx_condition(`condition`) has zero cardinality (all rows in old_products are 'old')
ALTER TABLE `old_products` DROP INDEX `idx_condition`;

-- 4. listings.idx_listings_title(title) is never used by leading-wildcard LIKE; ft_listings_search covers text search
ALTER TABLE `listings` DROP INDEX `idx_listings_title`;
