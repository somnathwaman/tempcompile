-- Migration 008: Add password authentication column for Hingoli Connect Partner (com.hellohingoli.info)
-- Safe, idempotent schema change on hingoliconnect_v1 ONLY.
-- Do NOT store plaintext passwords in Git; seed bcrypt hashes via runtime CLI/script.

ALTER TABLE partner_profiles
    ADD COLUMN password_hash VARCHAR(255) NULL AFTER phone;
