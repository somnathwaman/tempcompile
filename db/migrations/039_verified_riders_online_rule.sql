-- Migration 039: Enforce verified-only online riders & auto-online upon KYC verification
-- Database: hingoliconnect_v1 ONLY

UPDATE partner_profiles
   SET is_online = 0
 WHERE role IN ('bike_rider', 'auto_rider', 'cab_rider', 'tempo_driver')
   AND LOWER(COALESCE(kyc_status, '')) <> 'verified'
   AND is_online = 1;

DROP TRIGGER IF EXISTS trg_hc_rider_auto_online_on_verify;
DELIMITER //
CREATE TRIGGER trg_hc_rider_auto_online_on_verify
BEFORE UPDATE ON partner_profiles
FOR EACH ROW
BEGIN
    IF NEW.role IN ('bike_rider', 'auto_rider', 'cab_rider', 'tempo_driver') THEN
        IF LOWER(COALESCE(OLD.kyc_status, '')) <> 'verified'
           AND LOWER(COALESCE(NEW.kyc_status, '')) = 'verified' THEN
            SET NEW.is_online = 1;
        ELSEIF LOWER(COALESCE(NEW.kyc_status, '')) <> 'verified' THEN
            SET NEW.is_online = 0;
        END IF;
    END IF;
END//
DELIMITER ;
