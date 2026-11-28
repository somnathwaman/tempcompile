# Hingoli Connect Production Database (`hingoliconnect_v1`)

- **Host (Oracle Local):** `127.0.0.1:29333`
- **Host (Remote):** `130.210.121.23:29333`
- **Database Schema:** `hingoliconnect_v1` (`utf8mb4` / `utf8mb4_unicode_ci`)
- **Credentials:** Loaded at runtime via `/var/www/hingoliconnect/secrets.php` (outside web root) or `HINGOLICONNECT_DB_*` environment variables. Never store plaintext passwords in Git.

## Schema & Data Status

- **Source:** Migrated from TiDB Cloud (`hellohingoli`) on `2026-11-28` into dedicated Oracle Cloud MySQL 8.x schema `hingoliconnect_v1` (rebranded from initial `hingolihub_v1`).
- **Tables:** `40` tables (complete schema DDL stored in [`schema_prod.sql`](./schema_prod.sql)).
- **MySQL 8.x Compatibility Sanitization Applied:**
  - Renamed `6` TiDB unnamed indexes (`KEY `` (...)`) to `idx_tidb_unnamed_1..6`.
  - Deduplicated `5` schema-wide duplicate foreign key constraint names (`fk_1_dedup_*`) required by MySQL 8.x.
  - Stripped TiDB-specific `/*T![clustered_index] ... */` comments.
- **Note on TiDB Cloud Export (`ticloud s export download`):** `ticloud` CLI requires interactive login (`ticloud auth login`) or API keys; live data and schema were cleanly migrated directly from the project's TiDB Cloud endpoint and verified via `https://mpscabhyas.in/hingoliconnect/api/v1/health.php`.
