---
name: hingoliconnect-android
description: >-
  Cloud Antigravity build, GitHub Actions CI monitoring, Oracle MySQL hingoliconnect_v1 & PHP API v1 hosting, and Jetpack Compose modernization runbook for Hingoli Connect (omwaman1/HINGOLIHUBAPP).
---

# Hingoli Connect Android & API Runbook

Use this skill whenever building, modernizing, debugging, or deploying `app/`, `delivery-app/`, `sms-gateway/`, `db/`, or `web/api/v1/` in `omwaman1/HINGOLIHUBAPP`.

## 1. Cloud Build, Fast Push-First Testing & CI Rules (Mandatory)
- **NEVER run `./gradlew` on the Oracle ARM64 VPS** (`~11 GiB` RAM, `0 B` swap shared with live production MySQL).
- **Fast Push-First Local Testing (User Preference):** Always stage explicit files, commit, and `git push origin main` **immediately** after making edits so the user can press `Ctrl + T` → **Run ▶** in Android Studio on their local laptop to test right away without waiting for cloud CI.
- Wait on `.github/workflows/android-ci.yml` (`python3 scripts/ci_watch.py --watch`) for cloud APK / Play Store Release milestones or when the user asks for CI verification:
  ```bash
  # Watch latest push build on main
  python3 scripts/ci_watch.py --watch

  # Trigger manual compile check or release APK/AAB build
  python3 scripts/ci_watch.py --trigger --input build_release=true --input publish_release=false --watch

  # Extract concise Kotlin/Gradle compiler errors from a failed run
  python3 scripts/ci_watch.py --logs-only
  ```

## 2. Database & Hosted Oracle API v1
- **Production DB:** `hingoliconnect_v1` (`127.0.0.1:29333` / `130.210.121.23:29333`, 40 tables, DDL in `db/schema_prod.sql`).
- **Hosted API v1:** `https://mpscabhyas.in/hingoliconnect/api/v1/` deployed at `/var/www/hingoliconnect/api/v1/` with runtime DB credentials outside web root at `/var/www/hingoliconnect/secrets.php`.
- **Nginx Safety:** Validate `sudo php8.3 -l` on any modified PHP file and `sudo nginx -t` before reloading; verify `https://mpscabhyas.in/hingoliconnect/api/v1/health.php` and sibling sites (`/`, `/practice/`, `/antigravity/`) return HTTP 200.
- **Strictly Forbidden:** Never touch `mpscabhyas_v3`, `raw_database`, `marketing`, `examready_v1`, `examready_us_raw`, `examready_ind_v1`, or `examready_ind_raw`.

## 3. Modernization & Release Checklist
1. Migrate legacy `apiv5/` routes incrementally into `web/api/v1/` before switching `BuildConfig.API_BASE_URL` in `app/app/build.gradle.kts` and `delivery-app/app/build.gradle.kts`.
2. Keep `VoiceCallActivity` / `sms-gateway/` modernization aligned with Jetpack Compose Material 3 + Hilt + Coroutines.
3. Never commit `web/api/v1/secrets.php`, `*.jks`, `*.keystore`, or `firebase-service-account.json`.
