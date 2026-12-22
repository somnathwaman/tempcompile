-- Migration 033: Add Bike Ride support across hingoliconnect_v1

-- 1. Extend partner_profiles.role ENUM to include bike_rider
ALTER TABLE `partner_profiles`
  MODIFY COLUMN `role` ENUM(
    'bike_rider','auto_rider','cab_rider','tempo_driver','delivery_boy',
    'travel_agency','service_provider','shop_seller','business_directory',
    'real_estate','sell_old'
  ) NOT NULL DEFAULT 'service_provider';

-- 2. Extend service_bookings.vehicle_category ENUM to include bike
ALTER TABLE `service_bookings`
  MODIFY COLUMN `vehicle_category` ENUM('bike','auto','cab','tempo') DEFAULT NULL;

-- 3. Default dynamic fare rule for bike rides (₹15 up to 2 km, ₹6/km after, strictly 1 passenger)
INSERT INTO `ride_fare_rules`
  (`vehicle_type`, `base_fare`, `base_distance_km`, `per_km_rate`, `per_min_rate`, `min_fare`,
   `night_multiplier`, `default_passengers`, `max_passengers`, `base_passengers`, `per_passenger_delta`, `is_active`, `updated_at`)
VALUES
  ('bike', 15.00, 2.00, 6.00, 0.00, 15.00, 1.00, 1, 1, 1, 0.00, 1, NOW())
ON DUPLICATE KEY UPDATE
  `is_active` = 1,
  `updated_at` = NOW();

-- 4. Store backend-driven bike icon URL (can be swapped anytime without app rebuild)
INSERT INTO `app_config` (`config_key`, `config_value`)
VALUES ('bike_icon_url', 'https://hingoliconnect.in/uploads/r2_webp/assets/travel/hc_bike.webp')
ON DUPLICATE KEY UPDATE `config_value` = VALUES(`config_value`);
