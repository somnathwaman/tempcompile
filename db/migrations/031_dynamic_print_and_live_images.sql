-- Migration 031: DB-driven Print Order extra options + city_live_rates image_url
-- Removes hardcoded binding/pack/size multipliers from client and enables dynamic Hingoli Live crop images.

ALTER TABLE `print_rate_rules`
  ADD COLUMN `extra_options_json` TEXT NULL AFTER `sizes_json`;

UPDATE `print_rate_rules`
SET `extra_options_json` = '{"binding_fees":{"none":0,"spiral":30,"softcover":50,"hardcover":120},"size_multipliers":{"Legal":1.25,"A3":2.0,"A5":0.75,"B5":0.9}}'
WHERE `print_type` = 'book';

UPDATE `print_rate_rules`
SET `extra_options_json` = '{"size_multipliers":{"Legal":1.25,"A3":2.0,"A5":0.75,"B5":0.9}}'
WHERE `print_type` IN ('xerox', 'document');

UPDATE `print_rate_rules`
SET `extra_options_json` = '{"size_multipliers":{"5x7":1.6,"A4":3.2,"passport":3.5}}'
WHERE `print_type` = 'photo';

UPDATE `print_rate_rules`
SET `extra_options_json` = '{"pack_multipliers":{"100":1.0,"250":2.2,"500":3.8,"1000":6.5}}'
WHERE `print_type` = 'visiting_card';

ALTER TABLE `city_live_rates`
  ADD COLUMN `image_url` VARCHAR(500) NULL AFTER `extra_note`;
