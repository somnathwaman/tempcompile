-- Migration 012: Strict Single-Role Isolation, Ride/Delivery Offer Expiry & Dismissals,
-- and Service Price Catalog Units (hingoliconnect_v1)
-- Safe two-step enum transitions with zero data loss.

-- 1. Expand partner_profiles.role to include both old + new names for zero-downtime migration
ALTER TABLE partner_profiles
  MODIFY COLUMN role ENUM(
    'captain_auto','captain_cab','captain_tempo','service','shop','business',
    'auto_rider','cab_rider','tempo_driver','delivery_boy',
    'travel_agency','service_provider','shop_seller','business_directory'
  ) NOT NULL DEFAULT 'service_provider';

-- Map existing rows cleanly to the 8 immutable single roles
UPDATE partner_profiles SET role = 'auto_rider' WHERE role = 'captain_auto';
UPDATE partner_profiles SET role = 'cab_rider' WHERE role = 'captain_cab';
UPDATE partner_profiles SET role = 'tempo_driver' WHERE role = 'captain_tempo';
UPDATE partner_profiles SET role = 'service_provider' WHERE role = 'service';
UPDATE partner_profiles SET role = 'shop_seller' WHERE role = 'shop';
-- Tuljai Tours & Travels (partner_id=1) & any travel agency become travel_agency
UPDATE partner_profiles
  SET role = 'travel_agency'
  WHERE role = 'business' AND (business_name LIKE '%Travel%' OR business_name LIKE '%Tour%' OR name LIKE '%Travel%' OR name LIKE '%Tour%' OR partner_id = 1);
UPDATE partner_profiles SET role = 'business_directory' WHERE role = 'business';

-- Narrow partner_profiles.role strictly to the 8 immutable single roles
ALTER TABLE partner_profiles
  MODIFY COLUMN role ENUM(
    'auto_rider','cab_rider','tempo_driver','delivery_boy',
    'travel_agency','service_provider','shop_seller','business_directory'
  ) NOT NULL DEFAULT 'service_provider';

-- 2. Expand service_bookings for vehicle-type dispatch & offer expiry
ALTER TABLE service_bookings
  MODIFY COLUMN booking_type ENUM('service','doctor','transport','car_rental','tempo_rental','quote') NOT NULL DEFAULT 'service',
  MODIFY COLUMN status ENUM('pending','confirmed','accepted','in_progress','completed','cancelled','expired') NOT NULL DEFAULT 'confirmed',
  ADD COLUMN vehicle_category ENUM('auto','cab','tempo') NULL AFTER vehicle_type,
  ADD COLUMN offer_expires_at DATETIME NULL AFTER ride_completed_at;

-- Backfill vehicle_category on existing transport rows
UPDATE service_bookings
  SET vehicle_category = CASE
    WHEN LOWER(COALESCE(vehicle_type, listing_title)) LIKE '%tempo%'
      OR LOWER(COALESCE(vehicle_type, listing_title)) LIKE '%ace%'
      OR LOWER(COALESCE(vehicle_type, listing_title)) LIKE '%eicher%'
      OR LOWER(COALESCE(vehicle_type, listing_title)) LIKE '%pickup%'
      OR LOWER(COALESCE(vehicle_type, listing_title)) LIKE '%shift%' THEN 'tempo'
    WHEN LOWER(COALESCE(vehicle_type, listing_title)) LIKE '%cab%'
      OR LOWER(COALESCE(vehicle_type, listing_title)) LIKE '%car%'
      OR LOWER(COALESCE(vehicle_type, listing_title)) LIKE '%dzire%'
      OR LOWER(COALESCE(vehicle_type, listing_title)) LIKE '%ertiga%'
      OR LOWER(COALESCE(vehicle_type, listing_title)) LIKE '%innova%'
      OR LOWER(COALESCE(vehicle_type, listing_title)) LIKE '%suv%' THEN 'cab'
    ELSE 'auto'
  END
  WHERE booking_type IN ('transport','car_rental','tempo_rental') AND vehicle_category IS NULL;

-- 3. Ride offer dismissals (permanent per-rider decline / 30s timeout)
CREATE TABLE IF NOT EXISTS ride_offer_dismissals (
  booking_id BIGINT UNSIGNED NOT NULL,
  partner_id BIGINT UNSIGNED NOT NULL,
  reason ENUM('declined','timeout') NOT NULL DEFAULT 'declined',
  dismissed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (booking_id, partner_id),
  KEY idx_rod_partner (partner_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Expand orders for dedicated delivery_boy dispatch & 'packed' state
ALTER TABLE orders
  MODIFY COLUMN order_status ENUM('pending','confirmed','processing','packed','accepted','out_for_delivery','shipped','delivered','cancelled') NOT NULL DEFAULT 'pending',
  ADD COLUMN delivery_partner_id BIGINT UNSIGNED NULL AFTER delivery_user_id,
  ADD COLUMN delivery_offer_expires_at DATETIME NULL AFTER delivery_accepted_at,
  ADD COLUMN delivery_otp VARCHAR(6) NULL AFTER delivery_offer_expires_at;

-- 5. Delivery offer dismissals (permanent per-delivery_boy decline / 30s timeout)
CREATE TABLE IF NOT EXISTS delivery_offer_dismissals (
  order_id BIGINT NOT NULL,
  partner_id BIGINT UNSIGNED NOT NULL,
  reason ENUM('declined','timeout') NOT NULL DEFAULT 'declined',
  dismissed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (order_id, partner_id),
  KEY idx_dod_partner (partner_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Rich Service Price Catalog unit on listing_price_list
ALTER TABLE listing_price_list
  ADD COLUMN price_unit ENUM('per_service','per_day','per_hour','per_visit','per_sqft','per_point','starting_from') NOT NULL DEFAULT 'per_service' AFTER discounted_price;

-- 7. Composite indexes for fast role-scoped queries
CREATE INDEX idx_sb_dispatch ON service_bookings (vehicle_category, status, assigned_partner_id, offer_expires_at);
CREATE INDEX idx_ord_delivery_dispatch ON orders (order_status, delivery_partner_id, delivery_offer_expires_at);
CREATE INDEX idx_ppe_partner_type_status ON partner_pending_edits (partner_id, entity_type, status);
CREATE INDEX idx_sp_listing_active ON shop_products (listing_id, is_active, product_id);
