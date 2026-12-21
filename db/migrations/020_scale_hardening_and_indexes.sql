-- Migration 020: Scale Hardening, Crash Fixes, Multi-Device Partner Push Tokens,
-- Strict Non-Null Chat Uniqueness, Missing Hot Indexes, Redundant Index Cleanup,
-- Collation Unification & FULLTEXT Search Indexes.
-- Safe & idempotent: target schema hingoliconnect_v1 ONLY.

-- 1. CRITICAL: Fix INT UNSIGNED overflow for phone-as-user_id deletion requests
ALTER TABLE account_deletion_requests
    MODIFY COLUMN user_id BIGINT UNSIGNED NULL DEFAULT NULL;

-- 2. Multi-device FCM tokens for Partner App (backfilled from partner_profiles.fcm_token)
CREATE TABLE IF NOT EXISTS partner_fcm_tokens (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    partner_id BIGINT UNSIGNED NOT NULL,
    fcm_token VARCHAR(500) NOT NULL,
    device_info VARCHAR(255) DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_partner_fcm_token (fcm_token),
    KEY idx_pft_partner (partner_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO partner_fcm_tokens (partner_id, fcm_token, device_info)
SELECT partner_id, fcm_token, 'migrated_primary'
FROM partner_profiles
WHERE fcm_token IS NOT NULL AND fcm_token != '';

-- 3. Strict non-null UNIQUE keys on chat threads & conversations (prevents duplicate NULL-listing threads)
ALTER TABLE partner_chat_threads
    ADD COLUMN user_id_key BIGINT UNSIGNED GENERATED ALWAYS AS (IFNULL(user_id, 0)) STORED,
    ADD COLUMN listing_id_key BIGINT UNSIGNED GENERATED ALWAYS AS (IFNULL(listing_id, 0)) STORED,
    DROP INDEX uq_partner_user_listing,
    ADD UNIQUE KEY uq_pct_strict (partner_id, user_id_key, listing_id_key);

ALTER TABLE conversations
    ADD COLUMN listing_id_key BIGINT UNSIGNED GENERATED ALWAYS AS (IFNULL(listing_id, 0)) VIRTUAL,
    DROP INDEX uk_users_listing,
    ADD UNIQUE KEY uk_conv_users_listing_strict (user_one_id, user_two_id, listing_id_key);

-- 4. Missing hot & cleanup indexes
ALTER TABLE partner_profiles
    ADD KEY idx_partner_fcm_token (fcm_token),
    ADD KEY idx_partner_user_id (user_id);

ALTER TABLE webrtc_calls
    ADD KEY idx_wc_status_created (status, created_at);

ALTER TABLE webrtc_ice_candidates
    ADD KEY idx_wic_created (created_at);

ALTER TABLE user_notifications
    ADD KEY idx_un_created (created_at);

ALTER TABLE popup_ad_events
    ADD KEY idx_pae_created (created_at);

ALTER TABLE otp_send_logs
    ADD KEY idx_osl_status_sent (status, sent_at);

ALTER TABLE orders
    ADD KEY idx_orders_delivery_partner (delivery_partner_id, order_status);

ALTER TABLE order_items
    ADD KEY idx_oi_listing (listing_id);

ALTER TABLE old_products
    ADD KEY idx_op_listing (listing_id),
    ADD KEY idx_op_partner_status (partner_id, status);

ALTER TABLE real_estate_listings
    ADD KEY idx_re_partner_status (partner_id, status);

ALTER TABLE partner_chat_threads
    ADD KEY idx_pct_listing (listing_id);

ALTER TABLE reel_likes
    ADD KEY idx_rl_reel (reel_id);

ALTER TABLE reel_views
    ADD KEY idx_rv_reel (reel_id),
    ADD KEY idx_rv_watched (watched_at);

ALTER TABLE ride_offer_dismissals
    ADD KEY idx_rod_dismissed (dismissed_at);

ALTER TABLE delivery_offer_dismissals
    ADD KEY idx_dod_dismissed (dismissed_at);

ALTER TABLE service_bookings
    ADD KEY idx_sb_expire (booking_type, assigned_partner_id, status, offer_expires_at);

-- 5. Drop redundant left-prefix indexes (faster writes, smaller indexes)
ALTER TABLE cart_items DROP INDEX idx_cart_items_user;
ALTER TABLE enquiries DROP INDEX idx_listing;
ALTER TABLE listings DROP INDEX idx_city, DROP INDEX idx_listing_type, DROP INDEX idx_listings_type_status, DROP INDEX idx_user;
ALTER TABLE messages DROP INDEX idx_sender;
ALTER TABLE old_products DROP INDEX idx_status;
ALTER TABLE otp_send_logs DROP INDEX idx_recipient;
ALTER TABLE real_estate_listings DROP INDEX idx_re_status_type_deal;
ALTER TABLE service_bookings DROP INDEX idx_bookings_type;
ALTER TABLE shop_products DROP INDEX idx_listing, DROP INDEX idx_shop_products_listing_active;
ALTER TABLE users DROP INDEX idx_phone;

-- 6. Unify collations to utf8mb4_unicode_ci (prevents cross-table join index misses & errors)
ALTER TABLE app_config CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE cart_items CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE order_items CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE orders CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE otp_verifications CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE partner_wallet_transactions CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE partner_withdrawals CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE reel_likes CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE reel_views CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE ride_fare_rules CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE ride_stop_fares CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE service_pincodes CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE settings CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE user_addresses CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 7. FULLTEXT indexes for fast multi-word search (ready for English & Marathi queries)
ALTER TABLE listings ADD FULLTEXT KEY ft_listings_search (title, description, location);
ALTER TABLE old_products ADD FULLTEXT KEY ft_old_search (product_name, description, brand, city);
ALTER TABLE real_estate_listings ADD FULLTEXT KEY ft_re_search (title, description, location, area_text);
ALTER TABLE shop_products ADD FULLTEXT KEY ft_sp_search (product_name, description);
