-- Migration 037: Rapido-parity ride features (ratings, tips, share links, cancel reason, arrived_at)
-- Database: hingoliconnect_v1 ONLY

CREATE TABLE IF NOT EXISTS ride_ratings (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    partner_id BIGINT UNSIGNED NOT NULL,
    rating TINYINT UNSIGNED NOT NULL,
    tags_json JSON NULL,
    tip_amount DECIMAL(8,2) NOT NULL DEFAULT 0.00,
    comment VARCHAR(300) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_ride_rating_booking (booking_id),
    KEY idx_ride_rating_partner (partner_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ride_share_tokens (
    booking_id BIGINT UNSIGNED PRIMARY KEY,
    token VARCHAR(64) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at DATETIME NOT NULL,
    UNIQUE KEY uq_ride_share_token (token)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
