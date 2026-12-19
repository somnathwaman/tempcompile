-- Migration 016: Backend-driven remote configuration, landmarks & transport catalog
-- Scope: hingoliconnect_v1 ONLY (idempotent)

CREATE TABLE IF NOT EXISTS map_landmarks (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    name_en VARCHAR(120) NOT NULL,
    name_mr VARCHAR(120) NOT NULL,
    landmark_type ENUM('chowk','transit','hospital','market','road','colony','office','midc','other') NOT NULL DEFAULT 'other',
    latitude DECIMAL(10, 7) NOT NULL,
    longitude DECIMAL(10, 7) NOT NULL,
    is_popular TINYINT(1) NOT NULL DEFAULT 1,
    sort_order INT NOT NULL DEFAULT 0,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_landmark_name (name_en),
    KEY idx_active_sort (is_active, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS transport_catalog (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    code VARCHAR(40) NOT NULL,
    catalog_type ENUM('tempo','travel') NOT NULL DEFAULT 'tempo',
    name_mr VARCHAR(100) NOT NULL,
    name_en VARCHAR(100) NOT NULL,
    subtitle_mr VARCHAR(120) NULL,
    subtitle_en VARCHAR(120) NULL,
    flat_price_label VARCHAR(40) NULL,
    ac_rate_per_km DECIMAL(8,2) NULL,
    non_ac_rate_per_km DECIMAL(8,2) NULL,
    min_km INT NULL,
    image_url VARCHAR(500) NULL,
    sort_order INT NOT NULL DEFAULT 0,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_transport_code (code),
    KEY idx_type_active_sort (catalog_type, is_active, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed Hingoli landmarks (idempotent)
INSERT IGNORE INTO map_landmarks (name_en, name_mr, landmark_type, latitude, longitude, sort_order) VALUES
('Gandhi Chowk, Hingoli', 'गांधी चौक, हिंगोली', 'chowk', 19.7157000, 77.1494000, 1),
('Hingoli Bus Stand', 'हिंगोली बस स्टँड', 'transit', 19.7192000, 77.1462000, 2),
('Hingoli Railway Station', 'रेल्वे स्टेशन, हिंगोली', 'transit', 19.7082000, 77.1525000, 3),
('APMC Market Yard', 'मार्केट यार्ड, हिंगोली', 'market', 19.7235000, 77.1430000, 4),
('Civil Hospital Hingoli', 'सिव्हिल हॉस्पिटल, हिंगोली', 'hospital', 19.7115000, 77.1518000, 5),
('Akola Road / Vasmat Phata', 'अकोला रोड, हिंगोली', 'road', 19.7285000, 77.1420000, 6),
('Nanded Road / Paltan', 'नांदेड रोड, हिंगोली', 'road', 19.7010000, 77.1498000, 7),
('Risod Road / Santosh Nagar', 'रिसोड रोड, हिंगोली', 'road', 19.7210000, 77.1355000, 8),
('Station Road, Hingoli', 'स्टेशन रोड, हिंगोली', 'road', 19.7128000, 77.1506000, 9),
('Jawahar Nagar, Hingoli', 'जवाहर नगर, हिंगोली', 'colony', 19.7165000, 77.1458000, 10),
('Shastri Nagar, Hingoli', 'शास्त्री नगर, हिंगोली', 'colony', 19.7140000, 77.1538000, 11),
('Adarsh Colony, Hingoli', 'आदर्श कॉलनी, हिंगोली', 'colony', 19.7185000, 77.1545000, 12),
('Azad Maidan, Hingoli', 'आझाद मैदान, हिंगोली', 'chowk', 19.7136000, 77.1476000, 13),
('Collector Office, Hingoli', 'जिल्हाधिकारी कार्यालय, हिंगोली', 'office', 19.7204000, 77.1505000, 14),
('MIDC Area, Hingoli', 'एमआयडीसी, हिंगोली', 'midc', 19.7270000, 77.1585000, 15);

-- Seed tempo / goods transport catalog (idempotent)
INSERT IGNORE INTO transport_catalog (code, catalog_type, name_mr, name_en, subtitle_mr, subtitle_en, flat_price_label, ac_rate_per_km, image_url, sort_order) VALUES
('TataAce', 'tempo', 'छोटा हत्ती (Ace)', 'Tata Ace', '750 kg • घर/दुकान', '750 kg • Mini Truck', '₹250+', 18.00, 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/tempo_ace.png', 1),
('BoleroPickup', 'tempo', 'बोलेरो पिकअप', 'Bolero Pik-Up', '1,500 kg • मोठे सामान', '1,500 kg • Heavy', '₹450+', 22.00, 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/tempo_pickup.png', 2),
('Eicher', 'tempo', 'आयशर टेम्पो', 'Eicher Container', '3,000 kg • कंटेनर', '3,000 kg • Container', '₹900+', 32.00, 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/tempo_eicher.png', 3),
('CargoAuto', 'tempo', 'लोडिंग ऑटो', 'Ape Cargo Auto', '500 kg • शहर लोडिंग', '500 kg • City Cargo', '₹180+', 14.00, 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/tempo_cargo_auto.png', 4);

-- Seed backend-driven app_config keys (skip if already customized)
INSERT IGNORE INTO app_config (config_key, config_value, description) VALUES
('support_phone', '02456796460', 'Official support phone number'),
('support_whatsapp', '+912456796460', 'Official WhatsApp support number'),
('support_email', 'support@hingoliconnect.in', 'Official support email'),
('plan_monthly_inr', '199', 'Business/service monthly boost subscription fee (INR)'),
('bid_step_inr', '99', 'Per-position competitor rank boost bid step (INR)'),
('old_listing_fee_inr', '99', 'One-time fee for listing second-hand/old items (INR)'),
('partner_play_store_url', 'https://play.google.com/store/apps/details?id=com.hellohingoli.info', 'Partner app Play Store URL'),
('fallback_bazaar_hero_url', 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/home/hero_bazaar.png', 'Fallback Bazaar hero image URL'),
('bazaar_festival_banner_url', 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/bazaar/img_bazaar_festival_banner.png', 'Bazaar festival banner image URL'),
('social_links_json', '[{"key":"instagram","title":"Instagram","url":"https://www.instagram.com/hingolihub","icon_url":"https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/social/instagram.png"},{"key":"facebook","title":"Facebook","url":"https://www.facebook.com/hingolihub","icon_url":"https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/social/facebook.png"},{"key":"playstore","title":"Play Store","url":"https://play.google.com/store/apps/details?id=com.hingoli.hub","icon_url":"https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/social/playstore.png"},{"key":"whatsapp","title":"WhatsApp","url":"https://wa.me/912456796460?text=Hingoli%20Connect","icon_url":"https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/social/whatsapp.png"}]', 'Home screen community social cards JSON'),
('webrtc_ice_servers_json', '[{"urls":"stun:stun.l.google.com:19302"},{"urls":"stun:stun1.l.google.com:19302"},{"urls":"stun:stun.cloudflare.com:3478"},{"urls":"turn:openrelay.metered.ca:80","username":"openrelayproject","credential":"openrelayproject"},{"urls":"turn:openrelay.metered.ca:443","username":"openrelayproject","credential":"openrelayproject"},{"urls":"turn:openrelay.metered.ca:443?transport=tcp","username":"openrelayproject","credential":"openrelayproject"}]', 'WebRTC STUN/TURN ICE server list (rotatable live from backend)'),
('ride_cancel_reasons_json', '[{"en":"Customer not responding","mr":"ग्राहक प्रतिसाद देत नाही"},{"en":"Customer asked to cancel","mr":"ग्राहकाने रद्द करण्यास सांगितले"},{"en":"Wrong pickup location","mr":"चुकीचे पिकअप ठिकाण"},{"en":"Vehicle / personal issue","mr":"वाहन किंवा वैयक्तिक अडचण"}]', 'Driver ride cancellation reasons (MR/EN)');
