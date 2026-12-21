-- 022: Fixed permanent 4-digit Ride Start PIN per customer on users.ride_pin.
-- Reused across all auto/cab/tempo rides so customers remember & share one PIN directly.

ALTER TABLE users
    ADD COLUMN ride_pin CHAR(4) NULL AFTER phone;

UPDATE users
   SET ride_pin = LPAD(FLOOR(1000 + RAND() * 9000), 4, '0')
 WHERE ride_pin IS NULL OR ride_pin = '';
