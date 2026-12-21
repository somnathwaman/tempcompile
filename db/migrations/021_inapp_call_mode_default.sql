-- 021: Default partner_profiles.call_mode to 'inapp' so all newly registered
-- drivers and partners receive Hingoli Connect in-app WebRTC calls by default.

ALTER TABLE partner_profiles
    MODIFY COLUMN call_mode ENUM('direct','inapp') NOT NULL DEFAULT 'inapp';

UPDATE partner_profiles
   SET call_mode = 'inapp'
 WHERE call_mode = 'direct';
