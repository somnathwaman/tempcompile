-- 023: Deactivate dummy auto/cab/tempo partners from live map/dispatch (preserving
-- Play Reviewer demo phone accounts offline for 5s hold login) and add customizable
-- per-passenger & spot-to-spot fare rule columns.

UPDATE partner_profiles
   SET is_online = 0, last_loc_at = NULL
 WHERE partner_id IN (2, 3, 4, 7, 8, 12);

ALTER TABLE ride_fare_rules
    ADD COLUMN default_passengers TINYINT UNSIGNED NOT NULL DEFAULT 3 AFTER night_multiplier,
    ADD COLUMN max_passengers TINYINT UNSIGNED NOT NULL DEFAULT 3 AFTER default_passengers,
    ADD COLUMN base_passengers TINYINT UNSIGNED NOT NULL DEFAULT 3 AFTER max_passengers,
    ADD COLUMN per_passenger_delta DECIMAL(8,2) NOT NULL DEFAULT 0.00 AFTER base_passengers;

UPDATE ride_fare_rules
   SET default_passengers = 3, max_passengers = 3, base_passengers = 3, per_passenger_delta = 0.00
 WHERE vehicle_type = 'auto';

UPDATE ride_fare_rules
   SET default_passengers = 4, max_passengers = 4, base_passengers = 4, per_passenger_delta = 0.00
 WHERE vehicle_type = 'cab';

UPDATE ride_fare_rules
   SET default_passengers = 2, max_passengers = 2, base_passengers = 2, per_passenger_delta = 0.00
 WHERE vehicle_type = 'tempo';

ALTER TABLE ride_stop_fares
    ADD COLUMN base_passengers TINYINT UNSIGNED NOT NULL DEFAULT 3 AFTER fixed_fare,
    ADD COLUMN per_passenger_delta DECIMAL(8,2) NOT NULL DEFAULT 0.00 AFTER base_passengers;

UPDATE ride_stop_fares SET base_passengers = 4 WHERE vehicle_type = 'cab';
UPDATE ride_stop_fares SET base_passengers = 3 WHERE vehicle_type = 'auto';

ALTER TABLE service_bookings
    ADD COLUMN passenger_count TINYINT UNSIGNED NULL AFTER vehicle_category;
