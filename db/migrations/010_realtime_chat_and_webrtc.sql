-- Migration 010: Real-time 2-way Chat (Consumer <-> Partner) + WebRTC Voice Call Signaling
-- + Per-user / Per-partner call_mode switch ('direct' dialer vs 'inapp' WebRTC call).
-- Strictly scoped to hingoliconnect_v1.

-- 1. Per-user & per-partner call preference switch ('direct' by default; flip to 'inapp' in DB)
ALTER TABLE partner_profiles
    ADD COLUMN call_mode ENUM('direct','inapp') NOT NULL DEFAULT 'direct' AFTER phone;

ALTER TABLE users
    ADD COLUMN call_mode ENUM('direct','inapp') NOT NULL DEFAULT 'direct' AFTER phone;

-- 2. Shared real-time chat threads (Consumer <-> Partner)
CREATE TABLE IF NOT EXISTS partner_chat_threads (
    thread_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    partner_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NULL,
    customer_name VARCHAR(120) NOT NULL DEFAULT 'Hingoli Customer',
    customer_phone VARCHAR(30) NULL,
    listing_id BIGINT UNSIGNED NULL,
    listing_title VARCHAR(200) NULL,
    last_message VARCHAR(500) NULL,
    last_sender ENUM('customer','partner') NOT NULL DEFAULT 'customer',
    unread_partner INT UNSIGNED NOT NULL DEFAULT 0,
    unread_user INT UNSIGNED NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (thread_id),
    UNIQUE KEY uq_partner_user_listing (partner_id, user_id, listing_id),
    KEY idx_pct_partner_upd (partner_id, updated_at),
    KEY idx_pct_user_upd (user_id, updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Shared real-time chat messages
CREATE TABLE IF NOT EXISTS partner_chat_messages (
    message_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    thread_id BIGINT UNSIGNED NOT NULL,
    sender_type ENUM('customer','partner') NOT NULL,
    sender_name VARCHAR(120) NOT NULL,
    message_text TEXT NOT NULL,
    is_read TINYINT(1) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (message_id),
    KEY idx_pcm_thread_id (thread_id, message_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. WebRTC voice call signaling sessions
CREATE TABLE IF NOT EXISTS webrtc_calls (
    call_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    caller_type ENUM('customer','partner') NOT NULL DEFAULT 'customer',
    caller_id BIGINT UNSIGNED NOT NULL,
    caller_name VARCHAR(120) NOT NULL DEFAULT 'Hingoli User',
    callee_type ENUM('customer','partner') NOT NULL DEFAULT 'partner',
    callee_id BIGINT UNSIGNED NOT NULL,
    callee_name VARCHAR(120) NOT NULL DEFAULT 'Business Owner',
    listing_id BIGINT UNSIGNED NULL,
    listing_title VARCHAR(200) NULL,
    status ENUM('ringing','connected','ended','rejected','missed') NOT NULL DEFAULT 'ringing',
    sdp_offer MEDIUMTEXT NULL,
    sdp_answer MEDIUMTEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    answered_at DATETIME NULL,
    ended_at DATETIME NULL,
    PRIMARY KEY (call_id),
    KEY idx_wc_callee_status (callee_type, callee_id, status, created_at),
    KEY idx_wc_caller_status (caller_type, caller_id, status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. WebRTC ICE candidates exchange
CREATE TABLE IF NOT EXISTS webrtc_ice_candidates (
    candidate_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    call_id BIGINT UNSIGNED NOT NULL,
    sender_side ENUM('caller','callee') NOT NULL,
    sdp_mid VARCHAR(64) NULL,
    sdp_mline_index INT NOT NULL DEFAULT 0,
    candidate_sdp TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (candidate_id),
    KEY idx_wic_call_side (call_id, sender_side, candidate_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
