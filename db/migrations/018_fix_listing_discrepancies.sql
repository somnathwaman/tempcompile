-- Migration 018: Fix listing creation discrepancies across Connect & Partner apps
-- 1. Allow Partner-only sell_old listings (old_products.user_id NULL) and remove default ₹99 fee
-- 2. Default old_products.status to 'pending' for consistent moderation across both apps
-- 3. Add listings.partner_id and make listings.user_id nullable for Partner-owned jobs/business/services

ALTER TABLE old_products
    MODIFY COLUMN user_id BIGINT UNSIGNED NULL DEFAULT NULL,
    MODIFY COLUMN listing_fee DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    MODIFY COLUMN listing_fee_status ENUM('unpaid','paid','waived') NOT NULL DEFAULT 'waived',
    MODIFY COLUMN status ENUM('pending','active','sold','expired','deleted') NULL DEFAULT 'pending';

ALTER TABLE listings
    MODIFY COLUMN user_id BIGINT UNSIGNED NULL DEFAULT NULL,
    ADD COLUMN partner_id BIGINT UNSIGNED NULL DEFAULT NULL AFTER user_id,
    ADD INDEX idx_listings_partner_type (partner_id, listing_type);

UPDATE app_config SET config_value = '0' WHERE config_key = 'old_listing_fee_inr';
