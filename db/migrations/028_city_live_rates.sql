-- Migration 028: Hingoli Live Pulse (Mandi Rates, Gold/Silver, Weather, Bus/Train Timetables & Bharti Alerts)
-- Powers the slim #0F172A LIVE ticker bar above Home top banners + dedicated "हिंगोली आजचे भाव" screen.

CREATE TABLE IF NOT EXISTS `city_live_rates` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `rate_group` ENUM('mandi','metal','weather','custom') NOT NULL,
  `code` VARCHAR(40) NOT NULL,
  `label_mr` VARCHAR(80) NOT NULL,
  `label_en` VARCHAR(80) NOT NULL,
  `price_text` VARCHAR(60) NOT NULL,
  `unit_mr` VARCHAR(40) DEFAULT NULL,
  `unit_en` VARCHAR(40) DEFAULT NULL,
  `change_text` VARCHAR(32) DEFAULT NULL,
  `change_dir` ENUM('up','down','flat') NOT NULL DEFAULT 'flat',
  `extra_note` VARCHAR(160) DEFAULT NULL,
  `source` VARCHAR(60) NOT NULL DEFAULT 'admin',
  `show_in_ticker` TINYINT(1) NOT NULL DEFAULT 1,
  `sort_order` INT NOT NULL DEFAULT 1,
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_clr_code` (`code`),
  KEY `idx_clr_group_active` (`rate_group`, `is_active`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `city_timetables` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `mode` ENUM('bus','train') NOT NULL,
  `route_title_mr` VARCHAR(120) NOT NULL,
  `route_title_en` VARCHAR(120) NOT NULL,
  `service_name` VARCHAR(80) DEFAULT NULL,
  `depart_time` VARCHAR(20) NOT NULL,
  `frequency_text` VARCHAR(60) DEFAULT NULL,
  `platform_or_bay` VARCHAR(60) DEFAULT NULL,
  `note_mr` VARCHAR(160) DEFAULT NULL,
  `sort_order` INT NOT NULL DEFAULT 1,
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_ct_mode_active` (`mode`, `is_active`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `city_bharti_alerts` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `title_mr` VARCHAR(160) NOT NULL,
  `title_en` VARCHAR(160) NOT NULL,
  `department` VARCHAR(120) DEFAULT NULL,
  `vacancies_text` VARCHAR(60) DEFAULT NULL,
  `last_date` VARCHAR(40) DEFAULT NULL,
  `apply_url` VARCHAR(512) DEFAULT NULL,
  `sort_order` INT NOT NULL DEFAULT 1,
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_cba_active` (`is_active`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed editable baseline Mandi, Metals & Weather rows (weather is auto-refreshed every 30 min via Open-Meteo)
INSERT INTO `city_live_rates`
  (`rate_group`, `code`, `label_mr`, `label_en`, `price_text`, `unit_mr`, `unit_en`, `change_text`, `change_dir`, `extra_note`, `source`, `show_in_ticker`, `sort_order`)
VALUES
  ('mandi', 'halad', 'हळद', 'Turmeric', '₹13,500', 'प्रतिक्विंटल', 'per quintal', '+₹150', 'up', 'हिंगोली कृषी उत्पन्न बाजार समिती (सरासरी)', 'apmc_baseline', 1, 1),
  ('mandi', 'soyabean', 'सोयाबीन', 'Soyabean', '₹4,650', 'प्रतिक्विंटल', 'per quintal', '+₹50', 'up', 'हिंगोली मंडी सरासरी भाव', 'apmc_baseline', 1, 2),
  ('mandi', 'kapus', 'कापूस', 'Cotton', '₹6,800', 'प्रतिक्विंटल', 'per quintal', 'स्थिर', 'flat', 'हिंगोली मंडी सरासरी भाव', 'apmc_baseline', 1, 3),
  ('mandi', 'chana', 'चणा', 'Gram', '₹5,400', 'प्रतिक्विंटल', 'per quintal', '+₹30', 'up', 'हिंगोली मंडी सरासरी भाव', 'apmc_baseline', 0, 4),
  ('mandi', 'toor', 'तूर', 'Toor Dal', '₹9,200', 'प्रतिक्विंटल', 'per quintal', 'स्थिर', 'flat', 'हिंगोली मंडी सरासरी भाव', 'apmc_baseline', 0, 5),
  ('metal', 'gold_24k', 'सोने 24K', 'Gold 24K', '₹78,500', 'प्रति 10 ग्रॅम', 'per 10g', NULL, 'flat', 'हिंगोली सराफा अंदाज (अद्ययावत करण्यायोग्य)', 'bullion_baseline', 1, 1),
  ('metal', 'gold_22k', 'सोने 22K', 'Gold 22K', '₹71,950', 'प्रति 10 ग्रॅम', 'per 10g', NULL, 'flat', 'दागिन्यांसाठी अंदाजे दर', 'bullion_baseline', 0, 2),
  ('metal', 'silver_1kg', 'चांदी', 'Silver', '₹92,000', 'प्रति 1 किलो', 'per 1kg', NULL, 'flat', 'हिंगोली सराफा अंदाज', 'bullion_baseline', 1, 3),
  ('weather', 'hingoli_weather', 'हवामान', 'Weather', '28°C', 'हिंगोली', 'Hingoli', NULL, 'flat', 'Open-Meteo द्वारे दर 30 मिनिटांनी अपडेट', 'open_meteo', 1, 1)
ON DUPLICATE KEY UPDATE
  `label_mr` = VALUES(`label_mr`),
  `label_en` = VALUES(`label_en`);

-- Seed Hingoli MSRTC Bus & Hingoli Deccan (HNL) Train starter timetables (editable anytime in DB)
INSERT INTO `city_timetables` (`mode`, `route_title_mr`, `route_title_en`, `service_name`, `depart_time`, `frequency_text`, `platform_or_bay`, `note_mr`, `sort_order`)
SELECT * FROM (
  SELECT 'bus' AS mode, 'हिंगोली → नांदेड' AS route_title_mr, 'Hingoli → Nanded' AS route_title_en, 'MSRTC लालपरी / शिवशाही' AS service_name, '06:00 AM - 09:30 PM' AS depart_time, 'दर 30 मिनिटांनी' AS frequency_text, 'बस स्टँड हिंगोली' AS platform_or_bay, 'औंढा / कळमनुरी मार्गे' AS note_mr, 1 AS sort_order
  UNION ALL SELECT 'bus', 'हिंगोली → पुणे', 'Hingoli → Pune', 'MSRTC स्लीपर / शिवशाही', '07:00 PM - 09:30 PM', 'दररोज रात्री', 'प्लॅटफॉर्म 1', 'परभणी-अहमदनगर मार्गे' , 2
  UNION ALL SELECT 'bus', 'हिंगोली → छत्रपती संभाजीनगर', 'Hingoli → Chhatrapati Sambhajinagar', 'MSRTC साधी / निमआराम', '06:30 AM - 05:30 PM', 'दर 1 तासाने', 'बस स्टँड हिंगोली', 'जिंतूर / जालना मार्गे', 3
  UNION ALL SELECT 'bus', 'हिंगोली → अकोला', 'Hingoli → Akola', 'MSRTC साधी / शिवशाही', '06:15 AM - 08:00 PM', 'दर 45 मिनिटांनी', 'बस स्टँड हिंगोली', 'वाशिम मार्गे', 4
  UNION ALL SELECT 'bus', 'हिंगोली → औंढा नागनाथ', 'Hingoli → Aundha Nagnath', 'MSRTC लोकल', '06:00 AM - 08:30 PM', 'दर 20 मिनिटांनी', 'लोकल वे', 'ज्योतिर्लिंग दर्शन बस', 5
  UNION ALL SELECT 'train', 'हिंगोली डेक्कन (HNL) → नांदेड / पूर्णा', 'Hingoli Deccan → Nanded / Purna', 'दक्षिण मध्य रेल्वे (SCR)', 'सकाळी व सायंकाळी', 'वेळापत्रक तपासा', 'स्टेशन: HNL', 'थेट गाड्यांसाठी NTES / Where Is My Train पहा', 1
  UNION ALL SELECT 'train', 'हिंगोली डेक्कन (HNL) → अकोला / नागपूर', 'Hingoli Deccan → Akola / Nagpur', 'दक्षिण मध्य रेल्वे (SCR)', 'दररोज सेवा', 'वेळापत्रक तपासा', 'स्टेशन: HNL', 'लाइव्ह रनिंग स्टेटससाठी तपासा', 2
  UNION ALL SELECT 'train', 'हिंगोली डेक्कन (HNL) → हैदराबाद / तिरुपती', 'Hingoli Deccan → Hyderabad / Tirupati', 'एक्सप्रेस सेवा', 'निवडक दिवस', 'आगाऊ तिकीट', 'स्टेशन: HNL', 'IRCTC / NTES वर वेळेची खात्री करा', 3
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM `city_timetables` LIMIT 1);

-- Seed editable Hingoli Bharti & Recruitment alerts (paired with live job listings from `listings` table)
INSERT INTO `city_bharti_alerts` (`title_mr`, `title_en`, `department`, `vacancies_text`, `last_date`, `apply_url`, `sort_order`)
SELECT * FROM (
  SELECT 'हिंगोली जिल्हा सरकारी भरती अपडेट्स' AS title_mr, 'Hingoli District Govt Recruitment Updates' AS title_en, 'जिल्हाधिकारी कार्यालय, हिंगोली' AS department, 'अधिकृत जाहिराती पहा' AS vacancies_text, 'नियमित अपडेट' AS last_date, 'https://hingoli.gov.in/notice_category/recruitment/' AS apply_url, 1 AS sort_order
  UNION ALL SELECT 'कोतवाल व महसूल भरती सूचना (हिंगोली)', 'Kotwal & Revenue Bharti Notice (Hingoli)', 'महसूल विभाग, हिंगोली', 'सूचना तपासा', 'अधिकृत पोर्टलवर', 'https://hingoli.gov.in/', 2
  UNION ALL SELECT 'जिल्हा रुग्णालय हिंगोली नोकरी व भरती', 'Civil Hospital Hingoli Vacancy Alerts', 'आरोग्य विभाग, हिंगोली', 'अपडेट्स पहा', 'अधिकृत पोर्टलवर', 'https://arogya.maharashtra.gov.in/', 3
) AS seed_b
WHERE NOT EXISTS (SELECT 1 FROM `city_bharti_alerts` LIMIT 1);
