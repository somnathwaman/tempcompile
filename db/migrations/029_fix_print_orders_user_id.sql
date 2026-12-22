-- Migration 029: Fix print_orders.user_id overflow for 10-digit phone-based user IDs
-- Production error caught: SQLSTATE[22003] Out of range value for column 'user_id' (was INT UNSIGNED)

ALTER TABLE `print_orders`
  MODIFY `user_id` BIGINT UNSIGNED DEFAULT NULL;
