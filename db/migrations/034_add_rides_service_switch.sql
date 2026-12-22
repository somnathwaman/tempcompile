-- Migration 034: Backend Master Switch & Scheduled Hours for Ride Services (Bike, Auto, Cab)
-- Managed directly in app_config (or via PUT /api/v1/admin/config) with instant APCu cache bust.
--
-- Instant kill switch:
--   UPDATE app_config SET config_value = 'false' WHERE config_key = 'rides_enabled';
-- Daily 6:00 AM - 11:00 PM IST schedule:
--   UPDATE app_config SET config_value = 'true' WHERE config_key = 'rides_auto_schedule_enabled';

INSERT INTO app_config (config_key, config_value, description) VALUES
  ('rides_enabled', 'true', 'Master switch for all ride services (bike/auto/cab). Set false to stop immediately.'),
  ('rides_auto_schedule_enabled', 'false', 'Enable automatic daily IST operating hours for rides (open/close times below).'),
  ('rides_open_time_ist', '06:00', 'Daily ride service open time in IST 24-hour HH:MM format.'),
  ('rides_close_time_ist', '23:00', 'Daily ride service close time in IST 24-hour HH:MM format (e.g. 23:00 = 11:00 PM).'),
  ('rides_closed_message_mr', 'सध्या राईड सेवा बंद आहे. सेवा वेळ: सकाळी ६:०० ते रात्री ११:०० वाजेपर्यंत.', 'Marathi message shown when rides are stopped manually or outside scheduled hours.'),
  ('rides_closed_message_en', 'Ride service is currently closed. Operating hours: 6:00 AM – 11:00 PM IST.', 'English message shown when rides are stopped manually or outside scheduled hours.')
ON DUPLICATE KEY UPDATE
  description = VALUES(description);
