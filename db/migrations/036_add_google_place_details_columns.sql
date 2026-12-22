-- Migration 036: Store Google Places Enterprise details on listing_google_places
-- Fetched once per unique google_place_id so listings never need repeat API calls.

ALTER TABLE listing_google_places
  ADD COLUMN primary_type VARCHAR(100) NULL AFTER matched_address,
  ADD COLUMN phone_national VARCHAR(40) NULL AFTER primary_type,
  ADD COLUMN website_url VARCHAR(500) NULL AFTER phone_national,
  ADD COLUMN google_rating DECIMAL(2,1) NULL AFTER website_url,
  ADD COLUMN google_review_count INT NULL AFTER google_rating,
  ADD COLUMN opening_hours_json TEXT NULL AFTER google_review_count,
  ADD COLUMN google_maps_uri VARCHAR(500) NULL AFTER opening_hours_json,
  ADD COLUMN details_fetched_at DATETIME NULL AFTER google_maps_uri;
