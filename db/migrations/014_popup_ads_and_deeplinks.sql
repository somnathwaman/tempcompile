-- Migration 014: Full-screen Popup Ads (image/video, portrait/landscape, deep-link CTA, targeting & frequency caps)
-- Target DB: hingoliconnect_v1 ONLY

CREATE TABLE IF NOT EXISTS popup_ads (
    ad_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(160) NOT NULL,
    target_app ENUM('both', 'connect', 'partner') NOT NULL DEFAULT 'both',
    media_type ENUM('image', 'video') NOT NULL DEFAULT 'image',
    portrait_url VARCHAR(512) NULL DEFAULT NULL COMMENT 'Vertical 9:16 image or MP4 URL',
    landscape_url VARCHAR(512) NULL DEFAULT NULL COMMENT 'Horizontal 16:9 image or MP4 URL',
    cta_text VARCHAR(80) NOT NULL DEFAULT 'पहा',
    cta_color VARCHAR(16) NOT NULL DEFAULT '#116DB6',
    deeplink_url VARCHAR(512) NOT NULL DEFAULT 'https://hingoliconnect.in/home',
    trigger_type ENUM('app_open', 'screen_visit', 'always') NOT NULL DEFAULT 'app_open',
    target_screens VARCHAR(512) NOT NULL DEFAULT '*' COMMENT 'CSV route keys: home,services,old,transport,listing,jobs,reels,account,requests,manage,inbox or *',
    show_frequency ENUM('once_ever', 'once_per_day', 'once_per_session', 'every_visit') NOT NULL DEFAULT 'once_per_day',
    max_impressions_per_user INT NOT NULL DEFAULT 0 COMMENT '0 = unlimited',
    auto_dismiss_seconds INT NOT NULL DEFAULT 0 COMMENT '0 = no timer (user X or video end)',
    dismiss_on_video_end TINYINT(1) NOT NULL DEFAULT 1,
    mute_video_by_default TINYINT(1) NOT NULL DEFAULT 0,
    delay_seconds INT NOT NULL DEFAULT 0,
    priority INT NOT NULL DEFAULT 100,
    is_active TINYINT(1) NOT NULL DEFAULT 0,
    starts_at DATETIME NULL DEFAULT NULL,
    ends_at DATETIME NULL DEFAULT NULL,
    impression_count BIGINT UNSIGNED NOT NULL DEFAULT 0,
    click_count BIGINT UNSIGNED NOT NULL DEFAULT 0,
    dismiss_count BIGINT UNSIGNED NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_popup_ads_active_app (is_active, target_app, priority, starts_at, ends_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS popup_ad_events (
    event_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    ad_id BIGINT UNSIGNED NOT NULL,
    app_name ENUM('connect', 'partner') NOT NULL,
    user_id BIGINT UNSIGNED NULL DEFAULT NULL,
    event_type ENUM('impression', 'click', 'dismiss') NOT NULL,
    screen_key VARCHAR(64) NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_popup_events_ad_time (ad_id, created_at),
    INDEX idx_popup_events_user (user_id, ad_id),
    CONSTRAINT fk_popup_events_ad FOREIGN KEY (ad_id) REFERENCES popup_ads(ad_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Inactive sample template so admin can clone/enable directly in DB when ready
INSERT INTO popup_ads (
    title, target_app, media_type, portrait_url, landscape_url,
    cta_text, cta_color, deeplink_url,
    trigger_type, target_screens, show_frequency,
    max_impressions_per_user, auto_dismiss_seconds, dismiss_on_video_end,
    mute_video_by_default, delay_seconds, priority, is_active
)
SELECT
    'Sample Hingoli Connect Launch Popup (Inactive)',
    'connect', 'image', NULL, NULL,
    'आता पहा', '#116DB6', 'https://hingoliconnect.in/services',
    'app_open', 'home', 'once_per_day',
    3, 8, 1,
    0, 1, 100, 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM popup_ads WHERE title = 'Sample Hingoli Connect Launch Popup (Inactive)'
);
