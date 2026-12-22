-- Migration 030: Print Order Dispatch to Delivery Boys + Dismissals Tracking
-- Supports atomic exclusive claim by any registered delivery_boy partner.

ALTER TABLE `print_orders`
  ADD COLUMN `assigned_partner_id` BIGINT UNSIGNED NULL AFTER `status`,
  ADD COLUMN `accepted_at` DATETIME NULL AFTER `assigned_partner_id`,
  ADD COLUMN `picked_up_at` DATETIME NULL AFTER `accepted_at`,
  ADD COLUMN `delivered_at` DATETIME NULL AFTER `picked_up_at`,
  ADD KEY `idx_po_assigned` (`assigned_partner_id`, `status`);

CREATE TABLE IF NOT EXISTS `print_order_dismissals` (
  `order_id` BIGINT UNSIGNED NOT NULL,
  `partner_id` BIGINT UNSIGNED NOT NULL,
  `reason` VARCHAR(24) NOT NULL DEFAULT 'declined',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`order_id`, `partner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
