# Hingoli Connect (`omwaman1/HINGOLIHUBAPP`) — Project Instructions

This configuration file (`GEMINI.md`) defines the architecture, build rules, database boundaries, and modernization directives for **Hingoli Connect** (`omwaman1/HINGOLIHUBAPP`).
> **Workspace Isolation:** This project is **100% isolated** from MPSC Abhyas Academy, ExamReady US, and ExamReady IND. Never mix packages, databases, release tags, secrets, or content across repositories.

---

## 1. Project Identity & Verified Stack

- **App Brand Name:** **Hingoli Connect** (`हिंगोली कनेक्ट`)
- **Repository:** `omwaman1/HINGOLIHUBAPP` (branch `main`; Oracle VPS path `/home/ubuntu/projects/hingolihubapp`)
- **Primary Database:** `hingoliconnect_v1` on Oracle Cloud Enterprise MySQL (`127.0.0.1:29333` / `130.210.121.23:29333`, 40 tables, `utf8mb4`, migrated from TiDB Cloud `hellohingoli`; schema in `db/schema_prod.sql`).
- **Oracle Hosted API v1:** `https://mpscabhyas.in/hingoliconnect/api/v1/` (Nginx-isolated under `/var/www/hingoliconnect/api/v1/`, runtime secrets stored outside web root at `/var/www/hingoliconnect/secrets.php`; health check at `health.php`).
- **Legacy API Base (to migrate):** `https://hellohingoli.com/apiv5/` (PHP router in `apiv5/`) and `https://hellohingoli.com/api` (in `website/js/api.js`).

### Android Multi-Module Workspace (Single Root Gradle Project)
Root Gradle project: `HingoliConnect` (`settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, root `gradlew`, shared root `HINGOLIHUBKEY`).
1. **Shared Core Module (`:core` -> `core/`):**
   - **Namespace:** `com.hingoli.core` (`compileSdk = 36`, `minSdk = 26`, pure Android library + Gson)
   - **Contents:** `HingoliConfig` (shared API/website/CDN/legal URLs & Hingoli coordinates), `CoreApiResponse` / `CorePagination`, `HingoliBrandPalette`.
2. **Main Consumer Marketplace App (`:consumer-app` -> `consumer-app/`):**
   - **App Name / Package:** `Hingoli Connect - Super app` (`com.hingoli.hub`) | **Version:** `1.0.8` (`versionCode = 8`, Play Production)
   - **Toolchain:** Gradle `8.9`, AGP `8.7.2`, Kotlin `2.0.21`, JDK `17`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`
   - **Stack:** Jetpack Compose (BOM `2024.11.00`), Material 3, Hilt `2.52`, Navigation Compose `2.8.4`, Retrofit `2.11.0`, OkHttp `4.12.0`, Coil `2.7.0`, DataStore `1.1.1`, Firebase RTDB & Messaging, Google Maps Compose, Razorpay Checkout, Media3 ExoPlayer, `:core`.
3. **Partner Companion App (`:partner-app` -> `partner-app/`):**
   - **App Name / Package:** `Hingoli Connect Partner` (`com.hellohingoli.info`) | **Version:** `2.0.0` (`versionCode = 4`, superseding old offline guide `versionCode = 3` on Play Production)
   - **Stack:** Jetpack Compose (BOM `2024.11.00`), Material 3, Hilt `2.61`, Retrofit `2.11.0`, DataStore `1.1.1`, Coil `2.7.0`, `:core` (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, 16 KB page-size aligned).
4. **SMS Gateway Utility App (`sms-gateway/`, standalone legacy Gradle project):**
   - **App Name / Package:** `SMS Gateway` (`com.hellohingoli.smsgateway`) | **Version:** `1.0` (`versionCode = 1`, `minSdk = 24`, `compileSdk = 35`)
   - **Stack:** Legacy XML/ViewBinding (`AppCompatActivity`, `RecyclerView`), Room `2.6.1`, Firebase RTDB/FCM.

---

## 2. Modernization & API Migration Directives

1. **Oracle Backend Consolidation:**
   - All new backend PHP 8.3 endpoints belong in `/var/www/hingoliconnect/api/v1/` (tracked in `web/api/v1/`), connecting exclusively to `hingoliconnect_v1` via `db_connect.php` and `/var/www/hingoliconnect/secrets.php`.
   - Progressively port endpoints from legacy `apiv5/` onto Oracle `/hingoliconnect/api/v1/` before switching `BuildConfig.API_BASE_URL` in `app/` and `delivery-app/`.
2. **Modern Android Architecture:**
   - Target 100% Jetpack Compose Material 3, Kotlin Coroutines/Flow, and clean MVVM + Hilt across `app/`, `delivery-app/`, and future `sms-gateway/` updates.
   - Keep ProGuard/R8 DTO rules intact whenever `isMinifyEnabled = true`.

---

## 3. Cloud Antigravity Mandatory Build & Boundary Rules

- **NEVER run `./gradlew` locally on the Oracle ARM64 VPS.** The Oracle VM has `~11 GiB` usable RAM with `0 B` swap and hosts live production MySQL (`mpscabhyas_v3`, `examready_v1`, `examready_ind_v1`, `hingoliconnect_v1`); running Gradle/Kotlin daemons there risks OOM kills.
- **Shared Oracle Infrastructure & Non-Disturbance Boundary (`docs/SHARED_INFRASTRUCTURE.md`):**
  - Read [`docs/SHARED_INFRASTRUCTURE.md`](./docs/SHARED_INFRASTRUCTURE.md) before any DB or VPS operation.
  - **Allowed Scope ONLY:** `hingoliconnect_v1`, `/var/www/hingoliconnect/`, and `omwaman1/HINGOLIHUBAPP` (`/home/ubuntu/projects/hingolihubapp`).
  - **Strictly FORBIDDEN Targets:** Never read, alter, drop, or touch `mpscabhyas_v3`, `marketing`, `raw_database`, `examready_v1`, `examready_us_raw`, `examready_ind_v1`, `examready_ind_raw`, `/var/www/mpscabhyas.in/html/`, `/var/www/raw_practice_panel/`, `/opt/mpsc-health/`, `/opt/antigravity-portal/`, `/home/ubuntu/projects/mpscabhyasacademy`, `/home/ubuntu/projects/exam-ready-us`, or `/home/ubuntu/projects/exam-ready-ind`.
  - **Shared VPS Safety:** Never bind reserved ports (`80`, `443`, `8765`, `8790`, `8791`, `8792`, `29333`, `33060`), never run unguarded `systemctl restart mysql/nginx/php8.3-fpm`, and leave `>= 3 GiB` RAM available for MySQL.
- **Always build and verify Android via GitHub Actions CI:**
  - Workflow: [`.github/workflows/android-ci.yml`](./.github/workflows/android-ci.yml) (JDK 17)
  - **Fast Push-First Local Testing Workflow (Mandatory User Preference):** The user tests UI/code iterations live in Android Studio on their local laptop (`Ctrl + T` → **Run ▶**). Always commit (`git add <explicit files>`) and `git push origin main` **immediately** after making edits so the user can pull and test right away without delay.
  - Only block/wait on `python3 scripts/ci_watch.py --watch` when producing a cloud Debug APK or Release `.aab`/APK milestone build (or when the user asks for cloud build verification).
  - Trigger manual compile/release builds with `python3 scripts/ci_watch.py --trigger --input build_release=true --input publish_release=false --watch`
  - Extract failed compiler/Gradle logs with `python3 scripts/ci_watch.py --logs-only`

---

## 4. Security & Secrets Hygiene

- **ZERO secrets in Git or markdown docs.** Never write database passwords, FTP passwords, keystore passwords, Firebase service account JSONs, or GitHub PATs into `GEMINI.md`, `PROJECT_STATE.md`, skills, or new commits.
- Reference runtime secret locations instead: `/var/www/hingoliconnect/secrets.php` (outside web root, `0640`), Oracle `.env`, GitHub Actions Secrets, or `/opt/antigravity-portal/secrets.json`.

---

## 5. Mandatory 4-Step End-of-Task Rule

Before finishing any task in **Hingoli Connect** (`omwaman1/HINGOLIHUBAPP`):
1. **Push Immediately for Local Testing:** Stage explicit file paths only (`git add <file1> <file2> ...` — never `git add -A` or `git add .`), verify `git diff --cached`, commit, and **`git push origin main` immediately** so the user can update (`Ctrl + T`) and test in Android Studio right away.
2. **Update `PROJECT_STATE.md`:** Record version changes, migrated endpoints/tables, and latest green CI Run ID (for milestones/releases).
3. **Verify CI on Release / Milestone Changes:** Run `python3 scripts/ci_watch.py --watch` when building a cloud Debug APK / Release bundle or when the user asks to verify CI, and confirm `Conclusion: success`.
4. **Sync & Security Check:** Pull cleanly on Oracle VPS (`git -C /home/ubuntu/projects/hingolihubapp pull --ff-only`) and confirm zero secrets were staged or written to docs.
