# Hingoli Hub (`omwaman1/HINGOLIHUBAPP`) — Living Project State

> **Single Source of Truth:** Read this file and [`GEMINI.md`](./GEMINI.md) at the start of every task in `omwaman1/HINGOLIHUBAPP`. Never write plaintext passwords, FTP keys, keystore passwords, or tokens into this file — reference `/var/www/hingolihub/secrets.php`, Oracle `.env`, or GitHub Actions Secrets instead.

---

## 1. Status Dashboard

| Field | Current Verified Value |
| :--- | :--- |
| **Main App (`app/`)** | Hingoli Hub (`com.hingoli.hub`) • `v1.0.5` (`versionCode = 5`) |
| **Delivery App (`delivery-app/`)** | Hingoli Delivery (`com.hingoli.delivery`) • `v1.0` (`versionCode = 1`) |
| **SMS Gateway (`sms-gateway/`)** | SMS Gateway (`com.hellohingoli.smsgateway`) • `v1.0` (`versionCode = 1`) |
| **GitHub Repository & Branch** | [`omwaman1/HINGOLIHUBAPP`](https://github.com/omwaman1/HINGOLIHUBAPP) • `main` |
| **Oracle Workspace Path** | `/home/ubuntu/projects/hingolihubapp` |
| **Oracle API v1 Endpoint** | `https://mpscabhyas.in/hingolihub/api/v1/` (`health.php` returning HTTP 200 JSON) |
| **Legacy API Base (Current App)** | `https://hellohingoli.com/apiv5/` (`apiv5/`) & `https://hellohingoli.com/api` (`website/js/api.js`) |
| **Production Database** | `hingolihub_v1` on Oracle Cloud Enterprise MySQL (`127.0.0.1:29333` / `130.210.121.23:29333`) • **40 tables** restored |

---

## 2. Verified Architecture & Modernization Plan

### 2.1 Current Codebase Inventory
- **`app/` (`com.hingoli.hub`):** Mostly Jetpack Compose Material 3 + Hilt + Retrofit + Coil + DataStore + Firebase RTDB/FCM + Razorpay + Media3 ExoPlayer (`compileSdk = 35`, `minSdk = 26`, Gradle `8.9`, AGP `8.7.2`, Kotlin `2.0.21`). Legacy gap: `VoiceCallActivity.kt` (`AppCompatActivity` + XML `activity_voice_call.xml`) and `BuildConfig.API_BASE_URL` pointing to Hostinger `apiv5/`.
- **`delivery-app/` (`com.hingoli.delivery`):** Jetpack Compose + Hilt + Retrofit + ZegoCloud (`compileSdk = 35`, `minSdk = 26`).
- **`sms-gateway/` (`com.hellohingoli.smsgateway`):** Legacy XML/ViewBinding (`AppCompatActivity`, `RecyclerView`) + Room `2.6.1` (`compileSdk = 35`, `minSdk = 24`).
- **`website/` & `apiv5/`:** Static HTML/JS storefront (`website/`) + PHP REST router (`apiv5/`) originally hosted on Hostinger against TiDB Cloud (`hellohingoli`).
- **`web/api/v1/` (Oracle Hosting):** New clean PHP 8.3 API layer (`/var/www/hingolihub/api/v1/` on Oracle VPS) backed by `hingolihub_v1` with credentials isolated at `/var/www/hingolihub/secrets.php`.

### 2.2 Target Modernization Roadmap
1. **Phase 1 (Complete):** Provision Oracle `hingolihub_v1`, migrate all 40 TiDB tables + production rows, host `/hingolihub/api/v1/health.php` behind Nginx, set up GitHub Actions CI (`android-ci.yml`) + `ci_watch.py`, and register in Cloud Antigravity Portal.
2. **Phase 2 (Next):** Port core `apiv5/` endpoints (`prefetch`, `app-config`, `auth/*`, `categories`, `listings`, `shop-products`, `old-products`, `orders`, `reels`) into `web/api/v1/` on Oracle, then point `BuildConfig.API_BASE_URL` and `website/js/api.js` to Oracle API v1.
3. **Phase 3:** Refactor remaining XML/AppCompat screens (`VoiceCallActivity`, `sms-gateway/`) to 100% Jetpack Compose Material 3 + Kotlin Coroutines + MVVM.

---

## 3. Database Snapshot (`hingolihub_v1`, 40 Tables)

- **Catalog & Listings:** `listings` (`365`), `business_listings` (`348`), `categories` (`293`), `shop_categories` (`97`), `listing_images` (`92`), `old_categories` (`85`), `old_products` (`40`), `shop_products` (`29`), `listing_price_list` (`20`), `reviews` (`16`), `reels` (`13`), `reel_likes` (`28`), `reel_views` (`10`), `services_listings` (`12`), `job_listings` (`5`), `banners` (`3`), `cities` (`5`), `service_pincodes` (`4`), `states` (`1`).
- **Users, Orders & Notifications:** `user_notifications` (`353`), `otp_send_logs` (`182`), `user_fcm_tokens` (`139`), `otp_verifications` (`96`), `order_items` (`53`), `users` (`46`), `enquiries` (`44`), `orders` (`39`), `notification_logs` (`20`), `app_config` (`14`), `user_addresses` (`10`), `notification_settings` (`9`), `cart_items` (`8`), `gateway_devices` (`6`), `settings` (`2`), `delivery_users` (`1`), plus empty tables `calls`, `conversations`, `favorites`, `messages`, `notifications` (`0`).

---

## 4. Milestone History

### Milestone 1: Project Onboarding, Oracle `hingolihub_v1` Migration, API v1 Hosting & Portal Integration (2026-11-28)
- Analyzed `omwaman1/HINGOLIHUBAPP` (`app/` `com.hingoli.hub` v1.0.5, `delivery-app/` `com.hingoli.delivery` v1.0, `sms-gateway/` `com.hellohingoli.smsgateway` v1.0, `apiv5/`, `website/`, `firebase-functions/`), cloned locally (`hingolihubapp/`) and on Oracle (`/home/ubuntu/projects/hingolihubapp`).
- Provisioned isolated Oracle MySQL 8.x database `hingolihub_v1` (`127.0.0.1:29333`), migrated all **40 tables** and production rows from TiDB Cloud (`hellohingoli`) with MySQL 8 index/constraint sanitization (`6` unnamed keys renamed, `5` duplicate FK names deduplicated), and saved schema DDL to `db/schema_prod.sql`.
- Deployed `/var/www/hingolihub/api/v1/` (`health.php`, `db_connect.php`, `secrets.example.php`) with out-of-web-root `/var/www/hingolihub/secrets.php` and isolated Nginx location `/hingolihub/api/v1/` (`HTTP 200` JSON verified, `db_connected: true`, `table_count: 40`).
- Added `GEMINI.md`, `PROJECT_STATE.md`, `docs/SHARED_INFRASTRUCTURE.md`, `.agents/skills/hingolihub-android/SKILL.md`, `.github/workflows/android-ci.yml`, and `scripts/ci_watch.py`, and registered `hingolihubapp` in the Cloud Antigravity Portal.
