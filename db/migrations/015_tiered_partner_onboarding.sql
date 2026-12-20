-- Hingoli Connect Migration 015:
--   Risk-Based 3-Tier Partner Onboarding
--   - Tier 1 (sell_old, real_estate): zero ID docs, auto-login, kyc_status='unverified' (max 10 active+pending posts until verified)
--   - Tier 2 (service_provider, business_directory, shop_seller, travel_agency): shop/work photo only, no Aadhaar/PAN, auto-login, kyc_status='unverified'
--   - Tier 3 (auto_rider, cab_rider, tempo_driver, delivery_boy): Driving License + Selfie + Vehicle Photo, kyc_status='pending'

ALTER TABLE `partner_profiles`
    MODIFY `kyc_status` ENUM('unverified','pending','verified','rejected') NOT NULL DEFAULT 'pending';
