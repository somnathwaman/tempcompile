-- Migration 035: Global Backend Call Mode Switch (auto | direct | inapp)
-- Managed directly in app_config (or via PUT /api/v1/admin/config) with instant APCu cache bust.
--
-- Modes:
--   'auto'   -> respect each user/partner's individual `call_mode` setting (default)
--   'direct' -> force DIRECT SIM phone call for ALL customers, drivers, and businesses
--   'inapp'  -> force IN-APP WebRTC call for ALL customers, drivers, and businesses
--
-- Example:
--   UPDATE app_config SET config_value = 'direct' WHERE config_key = 'global_call_mode';

INSERT INTO app_config (config_key, config_value, description) VALUES
  ('global_call_mode', 'auto', 'Global call mode override for all customers, drivers, and businesses: auto | direct | inapp.')
ON DUPLICATE KEY UPDATE
  description = VALUES(description);
