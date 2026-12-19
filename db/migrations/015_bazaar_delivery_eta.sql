-- Migration 015: Backend-managed Bazaar Delivery Timeframes (global app_config + per-product override + IST cutoff Today/Tomorrow)
-- Target DB: hingoliconnect_v1 ONLY

ALTER TABLE shop_products
    ADD COLUMN IF NOT EXISTS delivery_eta_en VARCHAR(100) NULL DEFAULT NULL COMMENT 'Optional per-product label, e.g. Arriving in 30 mins',
    ADD COLUMN IF NOT EXISTS delivery_eta_mr VARCHAR(100) NULL DEFAULT NULL COMMENT 'Optional Marathi per-product label',
    ADD COLUMN IF NOT EXISTS delivery_cutoff_time VARCHAR(5) NULL DEFAULT NULL COMMENT 'Optional 24h IST cutoff HH:mm, e.g. 17:00 for 5 PM Today/Tomorrow';

INSERT INTO app_config (config_key, config_value) VALUES
    ('bazaar_delivery_eta_en', 'Arriving by 5 PM'),
    ('bazaar_delivery_eta_mr', 'संध्याकाळी 5 वाजेपर्यंत डिलिव्हरी'),
    ('bazaar_delivery_cutoff_time', '17:00'),
    ('bazaar_delivery_fee_label_en', 'Free Delivery'),
    ('bazaar_delivery_fee_label_mr', 'मोफत डिलिव्हरी')
ON DUPLICATE KEY UPDATE config_key = config_key;
