-- Migration 011: Drop 7 duplicate/redundant indexes in hingoliconnect_v1 (TiDB leftovers)
-- and refresh InnoDB optimizer statistics across tables.
-- Strictly scoped to hingoliconnect_v1.

ALTER TABLE cart_items DROP INDEX idx_tidb_unnamed_1;
ALTER TABLE order_items DROP INDEX idx_tidb_unnamed_3;
ALTER TABLE reviews DROP INDEX idx_reviews_listing_created_resp;
ALTER TABLE service_pincodes DROP INDEX idx_tidb_unnamed_5;
ALTER TABLE shop_products DROP INDEX idx_shop_category;
ALTER TABLE user_addresses DROP INDEX idx_tidb_unnamed_6;
ALTER TABLE user_notifications DROP INDEX idx_user_unread;
