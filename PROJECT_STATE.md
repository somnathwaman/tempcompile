# Hingoli Connect (`omwaman1/HINGOLIHUBAPP`) — Living Project State

> **Single Source of Truth:** Read this file and [`GEMINI.md`](./GEMINI.md) at the start of every task in **Hingoli Connect** (`omwaman1/HINGOLIHUBAPP`). Never write plaintext passwords, FTP keys, keystore passwords, or tokens into this file — reference `/var/www/hingoliconnect/secrets.php`, Oracle `.env`, or GitHub Actions Secrets instead.

---

## 1. Status Dashboard

| Field | Current Verified Value |
| :--- | :--- |
| **Main App (`app/`)** | **Hingoli Connect - Super app** (`हिंगोली कनेक्ट` / `com.hingoli.hub`) • `v1.0.8` (`versionCode = 8`, Play Console Production `8 (1.0.8)`) |
| **Delivery App (`delivery-app/`)** | **Hingoli Connect Delivery** (`com.hingoli.delivery`) • `v1.0` (`versionCode = 1`) |
| **SMS Gateway (`sms-gateway/`)** | SMS Gateway (`com.hellohingoli.smsgateway`) • `v1.0` (`versionCode = 1`) |
| **GitHub Repository & Branch** | [`omwaman1/HINGOLIHUBAPP`](https://github.com/omwaman1/HINGOLIHUBAPP) • `main` |
| **Latest Green Android CI Run** | `Run #50282848069` (`Hingoli Connect Android CI`, commit `9119b2c`, GitHub Release `connect-v1.0.8`, signed `HingoliConnect-v1.0.8-release.aab` committed to Google Play Production `8 (1.0.8)`) |
| **Debug APK Release Tag** | `connect-debug-latest` (GitHub Pre-release auto-updated on every `main` CI run) |
| **Oracle Workspace Path** | `/home/ubuntu/projects/hingolihubapp` |
| **Oracle API v1 Endpoint** | `https://hingoliconnect.in/api/v1/` (Let's Encrypt HTTPS active on `hingoliconnect.in` & `www.hingoliconnect.in`; backed by `/var/www/hingoliconnect/api/v1/` & `hingoliconnect_v1`) |
| **App API & Auth Mode** | `app/` using `https://hingoliconnect.in/api/v1/` (SSL pinning disabled; launch login open; ZegoCloud calling & Razorpay/new e-commerce removed; ₹199/mo subscription + ₹99/step competitor position slider + old paid listings active) |
| **Delivery / Web API Base** | `https://hingoliconnect.in/api/v1/` (`delivery-app/`, `website/js/api.js`, `website/*.html`) |
| **Production Database** | `hingoliconnect_v1` on Oracle Cloud Enterprise MySQL (`127.0.0.1:29333` / `130.210.121.23:29333`) • **46 tables** active (`listing_boost_orders`, `city_notices`, `civic_complaints`, `b2b_requirements`, `service_bookings`, `account_deletion_requests` added) |
| **Locked UI Theme & Font** | `HingoliConnectTheme` (`Color.kt` `#116DB6` Primary Blue, `#FFFFFF` Surface, `#F0F7FC` SurfaceVariant, `#F59E0B` Featured/Bid Amber, `#22C55E` Verified Green + `Type.kt` Roboto `Typography`) — preserve across city updates |

---

## 2. Verified Architecture & Modernization Plan

### 2.1 Current Codebase Inventory
- **`app/` (`com.hingoli.hub` — Hingoli Connect):** 100% Jetpack Compose Material 3 + Hilt + Retrofit + Coil + DataStore + Firebase RTDB/FCM + Google Maps/Location + Media3 ExoPlayer (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, `versionCode = 10`, `versionName = "1.0.10"`, Gradle `8.9`, AGP `8.7.2`, Kotlin `2.0.21`), pointing to `https://hingoliconnect.in/api/v1/`. ZegoCloud calling, Razorpay, and new-product e-commerce removed; business/service ₹199/mo subscription + ₹99/step competitor position bid slider + paid second-hand (`old_products`) listings active; `Color.kt`/`Theme.kt`/`Type.kt` theme & Roboto font locked by user preference.
- **`delivery-app/` (`com.hingoli.delivery` — Hingoli Connect Delivery):** Jetpack Compose + Hilt + Retrofit + ZegoCloud (`compileSdk = 35`, `minSdk = 26`).
- **`sms-gateway/` (`com.hellohingoli.smsgateway`):** Legacy XML/ViewBinding (`AppCompatActivity`, `RecyclerView`) + Room `2.6.1` (`compileSdk = 35`, `minSdk = 24`).
- **`website/` & `apiv5/`:** Static HTML/JS storefront (`website/`) + PHP REST router (`apiv5/`) rebranded to **Hingoli Connect**.
- **`web/api/v1/` (Oracle Hosting):** Clean PHP 8.3 API layer (`/var/www/hingoliconnect/api/v1/` on Oracle VPS) backed by `hingoliconnect_v1` with credentials isolated at `/var/www/hingoliconnect/secrets.php`.

### 2.2 Target Modernization Roadmap
1. **Phase 1 (Complete):** Provision Oracle `hingoliconnect_v1`, migrate all 40 TiDB tables + production rows, rebrand app/web/APIs/portal to **Hingoli Connect**, host `/hingoliconnect/api/v1/health.php` behind Nginx, set up GitHub Actions CI (`android-ci.yml`) + `ci_watch.py`, and verify green Android CI build.
2. **Phase 2 (Next):** Port core `apiv5/` endpoints (`prefetch`, `app-config`, `auth/*`, `categories`, `listings`, `shop-products`, `old-products`, `orders`, `reels`) into `web/api/v1/` on Oracle, then point `BuildConfig.API_BASE_URL` and `website/js/api.js` to Oracle API v1.
3. **Phase 3:** Refactor remaining XML/AppCompat screens (`VoiceCallActivity`, `sms-gateway/`) to 100% Jetpack Compose Material 3 + Kotlin Coroutines + MVVM.

---

## 3. Database Snapshot (`hingoliconnect_v1`, 40 Tables)

- **Catalog & Listings:** `listings` (`365`), `business_listings` (`348`), `categories` (`293`), `shop_categories` (`97`), `listing_images` (`92`), `old_categories` (`85`), `old_products` (`40`), `shop_products` (`29`), `listing_price_list` (`20`), `reviews` (`16`), `reels` (`13`), `reel_likes` (`28`), `reel_views` (`10`), `services_listings` (`12`), `job_listings` (`5`), `banners` (`3`), `cities` (`5`), `service_pincodes` (`4`), `states` (`1`).
- **Users, Orders & Notifications:** `user_notifications` (`353`), `otp_send_logs` (`182`), `user_fcm_tokens` (`139`), `otp_verifications` (`96`), `order_items` (`53`), `users` (`46`), `enquiries` (`44`), `orders` (`39`), `notification_logs` (`20`), `app_config` (`14`), `user_addresses` (`10`), `notification_settings` (`9`), `cart_items` (`8`), `gateway_devices` (`6`), `settings` (`2`), `delivery_users` (`1`), plus empty tables `calls`, `conversations`, `favorites`, `messages`, `notifications` (`0`).

---

## 4. Milestone History

### Milestone 10: Hingoli Connect - Super app v1.0.8 Play Console Production Release (`8 (1.0.8)`), Fast GPS Picker, Bazaar 100-Item Pagination & Legal Compliance (2026-12-18)
- **Fast Location & Map Picker (`HingoliMapComponents.kt`):** Added `navigationBarsPadding()` + `imePadding()` inside `HingoliLocationPickerSheet` so the `"हे लोकेशन निवडा"` action clears system navigation bars and keyboard; enabled fast fused/cached fixes (`setWaitForAccurateLocation(false)` + balanced/landmark fallbacks) so `"लोकेशन शोधत आहे..."` resolves quickly; added `100ms` debounce, local landmark pre-match, `ImeAction.Search`, and 1-tap auto-select confirmation.
- **Bazaar Bottom Bar Clearance & 100-Item Pagination (`OldCategoryScreen.kt`, `OldProductListViewModel.kt`, `OldProductListScreen.kt`, `SuperAppViewModel.kt`):** Added `.navigationBarsPadding()` and cleared the `68dp` bottom nav + `BazaarFloatingCartBar`; added incremental 100-item batch pagination (`loadMoreProducts()`) triggered near scroll end.
- **Rebrand & Legal Pages (`build.gradle.kts`, `strings.xml`, `values-mr/strings.xml`, `web/api/v1/*.html`):** Rebranded to **Hingoli Connect - Super app** (`versionCode = 8`, `versionName = "1.0.8"`), updated `privacy-policy.html`, `terms-of-service.html`, `refund-policy.html`, `about-app.html`, and `delete-account.html` for Services, Bazaar (Razorpay online checkout), Auto/Cab/Tempo Maps, Directory/Jobs, Firebase RTDB/FCM & Foreground Location, deployed to `/var/www/hingoliconnect/api/v1/`.
- **Website Portal Upgrade (`website/` -> `/var/www/hingoliconnect/`):** Rebranded `https://hingoliconnect.in/` to **Hingoli Connect - Super app** with updated ring logo (`images/logo.png`), 5-tab Mini-App layout (`Home`, `Services`, `Bazaar`, `Auto`, `Account`), live Cloudflare R2 Hero Banner carousel (`/api/v1/banners`), Bazaar shopping categories grid (`/api/v1/shop-categories`), live Bazaar `/api/v1/products` feed + 100-item incremental pagination (`listings.html?type=selling`), interactive 8-group Services category expand, Tour Sathi Cab & Shifting Sathi Tempo showcase with real Google-verified Hingoli travel agencies modal, 4 hero Social cards (`Instagram`, `Facebook`, `Play Store`, `WhatsApp`), and Razorpay-only checkout (`checkout.html`, `/orders/{id}/verify`).
- **CI Release & Google Play Console Production:** Verified GitHub Actions `Run #50282848069` (`success`, `connect-v1.0.8`) and uploaded/committed `HingoliConnect-v1.0.8-release.aab` (`versionCode = 8`) directly to Google Play Console **Production** (`status: completed`), updating `mr-IN` and `en-US` Store Listings (`title: "Hingoli Connect - Super app"`) and `contactWebsite` (`https://hingoliconnect.in`).

### Milestone 9: Clean 7-Item Home Launcher, Unique Job/Trade SVGs, Direct Bazaar (`New`/`Old`) & Owner Chat (`v1.0.10`) (2026-12-09)
- **Home Grid Cleanup (`HomeScreen.kt`):** Removed Wholesale & Near Me; kept only **Service**, **Book** (large `ic_rapido_auto` with no square card box), **Bazaar** (no `"old"`), **Search**, **Doctors**, **Hotels**, and **Jobs** with clean 1-word titles + header Chat shortcut.
- **Unique Trade/Job SVGs (`res/drawable/ic_svc_*.xml`, `SuperAppIcons.kt`, `JobsScreen.kt`, `CategoryScreen.kt`):** Upgraded `ic_svc_cleaning.xml` to a true *jhadu* broom SVG and added 13 unique colorful SVGs (`driver`, `computer`, `tutor`, `chef`, `security`, `sales`, `accountant`, `pest`, `camera`, `tractor`, `mason`, `bike_repair`, `milk`); matched subcategory & job titles before parent category so Services and Jobs never repeat icons.
- **Direct Bazaar (`OldCategoryScreen.kt`, `SuperAppViewModel.kt`, `ProductDetailScreen.kt`):** Replaced shop/B2B directory sections with a clean direct product grid + **New / Old** toggle (**New** shows `shop_products` with `₹` prices + Chat; **Old** hides prices and shows **Buy Now** opening direct 1-on-1 owner chat).
- **Direct Owner Chat Fix (`NetworkModule.kt`, `ProductDetailViewModel.kt`, `ConversationViewModel.kt`, `ConversationsListViewModel.kt`, `ListingDetailViewModel.kt`, `ChatRepository.kt`, `Screen.kt`, `AppNavigation.kt`):** Added condition-aware `old_product/{productId}?condition={condition}` routing to fix `shop_products`/`old_products` ID collisions and persistent guest user IDs (`TokenManager.getOrCreateEffectiveUserId()`) so both guests and logged-in buyers can open Firebase RTDB chat directly with listing owners. Verified `v1.0.10` (`versionCode = 10`) via GitHub Actions `Run #48308618144` (`success`, `4m26s`, `HingoliConnect-v1.0.10-debug.apk`, `26.28 MB`).

### Milestone 8: Colorful SVG/Blinkit/Rapido Icons, Live GPS Maps & Distance Fares (`v1.0.9`) (2026-12-09)
- Updated 5-Tab Bottom Bar & Home icons (`Screen.kt`, `MainActivity.kt`, `HomeScreen.kt`): renamed Tab 4 to **ऑटो (Auto)** with yellow-green auto art (`ic_rapido_auto`), Tab 2 **सेवा** with colorful Mechanic SVG (`ic_color_mechanic`), Tab 3 **बाजार** with colorful Shopping Bag (`ic_color_bag`), Tab 5 **शोध** (`ic_color_shodh`), and shifted **नोकरी (Jobs)** onto the Home screen.
- Replaced photo grids in **Services (`सेवा`)** with categorized colorful worker SVG tiles (`ic_svc_*.xml` + `serviceCategorySvgRes`) and upgraded **Bazaar (`बाजार`)** categories to Blinkit-style colorful vector tiles (`ic_bz_*.xml` + `bazaarCategorySvgRes`).
- Integrated `play-services-maps` / `maps-compose` (`MAPS_API_KEY` hook) + `FusedLocationProviderClient` real-time GPS permission & location tracking + Hingoli coordinate map (`HingoliMapComponents.kt`):
  - **Auto (`ऑटो`):** Live map tap-to-pick + Geocoder/landmark search + distance-calculated fare & ETA across uploaded **Auto**, **Cab**, and **Parcel** cards.
  - **Shodh (`शोध`):** Compact Hingoli map directly below the Search bar with live pins + GPS center button, followed immediately by category filter chips. Verified `v1.0.9` (`versionCode = 9`) via GitHub Actions `Run #48224615654` (`success`, `3m49s`, `HingoliConnect-v1.0.9-debug.apk`).

### Milestone 7: 5-Tab Color-Coded Mini-App Architecture (`v1.0.8`) & `hingoliconnect.in` Website (2026-12-09)
- Implemented Super-App Architecture v1.0 across `app/` (`versionCode = 8`, `versionName = "1.0.8"`):
  - Color-coded persistent 5-tab Bottom Bar (`होम #0B63B8`, `सेवा #0D9488`, `बाजार #EA580C`, `प्रवास #4F46E5`, `शोध/नोकरी #1E293B/#6D28D9`) with top accent indicator bars, tinted active pills, per-tab state preservation, and pre-selected filter deep-linking from Tab 1's 3×3 Super-App Launcher (`MainActivity.kt`, `Screen.kt`, `AppNavigation.kt`, `Color.kt`, `DrawerContent.kt`).
  - Upgraded **Seva** (3×2 service verticals, Live Slot Booking widget, Provider onboarding, Clinics/Labs mode), **Bazaar** (cart/saved badge, 5 horizontal filter chips, 4-col core market categories, Grocery/Food/B2B/₹99 Old Ads sections), **Pravas** (GPS pickup, destination `"कोठे जायचे आहे?"`, Hingoli landmarks, Auto/Cab/Tempo booking), and **Shodh/Nokri** (Directory Call/WhatsApp/Map + Jobs Portal + City Bulletin/Mandi rates & grievance dialog).
- Upgraded `website/` (`index.html`, `css/styles.css`, `js/api.js`, `js/app.js`, `listings.html`, `listing-detail.html`) into a bilingual Marathi/English live Super-App portal synced to `https://hingoliconnect.in/api/v1/` and deployed to `/var/www/hingoliconnect/` (`https://hingoliconnect.in/` returning `HTTP 200`). Verified `app/` `v1.0.8` (`versionCode = 8`) Debug compile on GitHub Actions `Run #48220044914` (`success`, `3m50s`, `HingoliConnect-v1.0.8-debug.apk`).

### Milestone 6: Domain Migration (`hingoliconnect.in`), SSL & API 36 Release `v1.0.7` (2026-12-08)
- Verified public DNS (`hingoliconnect.in` and `www.hingoliconnect.in` -> `130.210.121.23`) and provisioned Let's Encrypt HTTPS (`certbot --nginx`) on isolated `/etc/nginx/sites-available/hingoliconnect.in` (`HTTP 200` across `/`, `/privacy-policy.html`, `/delete-account.html`, `/terms-of-service.html`, `/refund-policy.html`, `/about-app.html`, `/api/v1/health.php`, and `/api/v1/`).
- Migrated domain, support email (`support@hingoliconnect.in`), temp registration email domain (`@temp.hingoliconnect.in`), deep links (`hingoliconnect.in`, `www.hingoliconnect.in`), Play Store links, sitemap/robots, and legal pages across `app/`, `delivery-app/`, `web/api/v1/`, and `website/` while preserving Firebase RTDB URLs and `sms-gateway` package ID.
- Bumped `app/` to `versionCode = 7`, `versionName = "1.0.7"`, `compileSdk = 36`, `targetSdk = 36`, and `BuildConfig.API_BASE_URL = "https://hingoliconnect.in/api/v1/"`, verified via GitHub Actions `Run #48112755120` (`success`, `19m42s`) publishing signed release tag `connect-v1.0.7`.

### Milestone 5: Google Play Store Legal Pages & Account Deletion Endpoint (2026-12-08)
- Added `account_deletion_requests` (`db/migrations/003_account_deletion.sql`) on `hingoliconnect_v1` (now **46 tables**) and `POST /account-deletion` handler in `web/api/v1/helpers/super_app.php` + `web/api/v1/index.php`.
- Authored & deployed Play-Console-compliant HTML pages under `web/api/v1/` -> `/var/www/hingoliconnect/api/v1/` (`privacy-policy.html`, interactive `delete-account.html`, `terms-of-service.html`, `refund-policy.html`, `about-app.html`), removing stale Razorpay / ZegoCloud / COD / legacy-domain claims and verifying `HTTP 200` over HTTPS (`https://mpscabhyas.in/hingoliconnect/api/v1/...`).

### Milestone 4: Mockup-Exact UI Polish, Scroll Smoothness & Flow Bug Repairs (2026-12-08)
- **Scroll & Rendering Performance:** Configured shared Coil `ImageLoaderFactory` (`HingoliHubApp.kt`: 22% RAM cache, 64 MB disk cache, hardware bitmaps, `crossfade(false)`), moved `BannerCarousel` pager offset reads strictly inside `graphicsLayer{}`, added `SmoothThumbImage` downsampling (`SuperAppIcons.kt`), replaced nested `LazyVerticalGrid` in `ListingDetailScreen.kt` with flat `chunked(3)` rows, and eliminated per-card dynamic shadow/star-loop bloat across scrolling lists.
- **Icons, Fonts & Mockup Fidelity:** Refined `Type.kt` geometric hierarchy on the locked sans-serif/Roboto family, created `HingoliConnectLogoMark` & multi-tone `IllustratedIconBadge` (`SuperAppIcons.kt`), aligned 5-tab bar (`Home`, `Market`, `Services`, `Directory`, `City Hub`), rebuilt Services (4×2 illustrated categories + Verified Local Experts + Quick Filters + Service Checkout sheet), Directory (5 underline tabs + 3×2 categories + Call/WhatsApp/Map/Boost cards), Market (2-column Used Grid + B2B tab), Jobs (4 filter tabs + Apply Now + 2×2 Helplines), Post Ad (Mockup category picker + `POST /old-products` ₹99 flow), Near Me Canvas map radar, Transport Canvas route map, Storefront circular actions, and Messages header tabs.
- **Activity Link & Open-Login Flow Fixes:** Fixed `MainActivity.kt`, `ListingDetailScreen.kt`, `ListingDetailViewModel.kt`, `ProductDetailScreen.kt`, `ProductDetailViewModel.kt`, `ListingFormViewModel.kt`, `web/api/v1/index.php`, and `web/api/v1/helpers/reviews.php` so Drawer links, Help chat, Seller chat, Reviews, Used Ad submission, and all promotional banners (`handleBannerNavigation`) work end-to-end without Login blocking while login is disabled.

### Milestone 3: Hingoli Connect City Super App Transformation & DB/API Sync (2026-12-08)
- Migrated `hingoliconnect_v1` via `db/migrations/002_super_app_schema_and_seed.sql` to **45 tables** (`city_notices`, `civic_complaints`, `b2b_requirements`, `service_bookings`), seeded Hingoli city listings (`383` active listings, `46` categorized `old_products` after backfilling 36 NULL category links, `Wholesale & B2B` category tree `150200..150205`, and 8 city notices / APMC Mandi rates).
- Deployed `web/api/v1/helpers/super_app.php` & updated `web/api/v1/index.php` (`/super-app-hub`, `/city-notices`, `/civic-complaints`, `/b2b/requirements`, `/bookings`, `/nearby`, `/favorites`, `/favorites/toggle`, `/partner/summary`, `/old-products/{id}/bid`), passing `php8.3 -l` and HTTP 200 verification.
- Transformed Android `app/` into a consistent 5-tab Super App (`Home`, `Services`, `Directory`, `Market`, `City Hub`) preserving locked `Color.kt`/`Type.kt` theme: Navy Super App Header + 3×3 Hub Grid on `HomeScreen`, 1-Click Pay-After-Service Booking in `CategoryScreen`, ₹99 Old Ad + B2B shortcuts in `OldCategoryScreen`, City Helplines in `JobsScreen`, Directions/WhatsApp/Save/Book actions in `ListingDetailScreen`, plus dedicated Compose screens in `ui/superapp/` (`CityHubScreen`, `B2bWholesaleScreen`, `NearMeScreen`, `FoodDeliveryScreen`, `HealthEmergencyScreen`, `CityTransportScreen`, `PartnerDashboardScreen`, `MyBookingsScreen`, `SavedFavoritesScreen`).

### Milestone 2: Full Rebrand to Hingoli Connect Across App, Web, Database (`hingoliconnect_v1`), API v1 & Portal (2026-11-28)
- Rebranded Android `app/` (`strings.xml`, `values-mr/strings.xml`, `themes.xml`, `AndroidManifest.xml`, `Theme.kt` -> `HingoliConnectTheme`, `HingoliConnectTopAppBar.kt`, share/Razorpay/Chat/login/call/OTP screens, supporting both `hingoliconnect://reel` and legacy `hingolihub://reel`) and `delivery-app/` (`Hingoli Connect Delivery`).
- Rebranded `website/` (22 HTML/CSS/JS/robots files), `apiv5/` (11 PHP/HTML/doc files), `.agent/workflows/`, `.github/workflows/`, `.agents/skills/hingoliconnect-android/SKILL.md`, `GEMINI.md`, `PROJECT_STATE.md`, and `docs/SHARED_INFRASTRUCTURE.md`.
- Migrated all **40 tables** cleanly to `hingoliconnect_v1` on Oracle MySQL (`127.0.0.1:29333`), deployed `/var/www/hingoliconnect/api/v1/` behind Nginx (`/hingoliconnect/api/v1/health.php` returning HTTP 200 JSON with `app: "Hingoli Connect"`, `target_db: "hingoliconnect_v1"`, `table_count: 40`), and updated the Cloud Antigravity Portal UI & API metadata to **Hingoli Connect**.

### Milestone 1: Initial Onboarding, TiDB Migration & Portal Integration (2026-11-28)
- Analyzed `omwaman1/HINGOLIHUBAPP` (`app/`, `delivery-app/`, `sms-gateway/`, `apiv5/`, `website/`, `firebase-functions/`), migrated all **40 tables** from TiDB Cloud (`hellohingoli`) with MySQL 8 index/constraint sanitization (`6` unnamed keys renamed, `5` duplicate FK names deduplicated), and wired GitHub Actions CI + `scripts/ci_watch.py` + Cloud Antigravity Portal integration.
