# Shared Oracle Infrastructure & Multi-Project Isolation Boundary Map

> **Critical Infrastructure Directive:** Multiple independent projects share a **single Oracle Cloud Always Free ARM64 VPS** (`mpsc-mysql-production`, `130.210.121.23`, `aarch64`, `~11 GiB` usable RAM, `0 B` swap) and a **single MySQL 8.x instance** (`127.0.0.1:29333`).  
> **Zero Secrets Policy:** Never store plaintext passwords, API keys, proxy keys, keystore secrets, or tokens in this document. Reference Oracle `.env`, GitHub Actions Secrets, runtime PHP/DB configs (`/var/www/hingoliconnect/secrets.php`), or `/opt/antigravity-portal/secrets.json` instead.

---

## 1. Verified Shared Oracle Host Inventory (`130.210.121.23`)

### 1.1 Databases (8 Application Schemas on MySQL 8.x `127.0.0.1:29333` / `0.0.0.0:29333`, `mysql.service`)
| Database Schema | Owner Project | Allowed Projects | Isolation Boundary |
| :--- | :--- | :--- | :--- |
| `mpscabhyas_v3` | MPSC Abhyas Academy | MPSC Student (`app/`, `web/`), MPSC Admin (`whatsapp_proxy/`), Question Pipeline | **FORBIDDEN** to `exam-ready-us`, `exam-ready-ind`, and `hingolihubapp` (Hingoli Connect) |
| `marketing` | MPSC Abhyas Outreach | MPSC Marketing & Admin outreach only | **FORBIDDEN** to `exam-ready-us`, `exam-ready-ind`, `hingolihubapp` (Hingoli Connect), and unrelated edits |
| `raw_database` | Private Raw Practice Panel (Track 5) | `omwaman1/mpsc-raw-practice-panel` (`/practice/`) read-only staging | **AIR-GAPPED:** Never sync to `mpscabhyas_v3`; **FORBIDDEN** to `exam-ready-us`, `exam-ready-ind`, and `hingolihubapp` |
| `examready_v1` | ExamReady US (`goexamready.com`) | `omwaman1/exam-ready-us` (`db/schema.sql`, Hostinger `web/api/v1/`) | **FORBIDDEN** to MPSC, `exam-ready-ind`, and `hingolihubapp` (Hingoli Connect) |
| `examready_us_raw` | ExamReady US Raw Staging | `omwaman1/exam-ready-us` (`db/schema_raw.sql`) ingestion/staging only | **AIR-GAPPED** from `examready_v1`; **FORBIDDEN** to MPSC, `exam-ready-ind`, and `hingolihubapp` |
| `examready_ind_v1` | ExamReady IND (`goexamready.com/ind/`) | `omwaman1/exam-ready-ind` (`db/schema_prod.sql`, `web/api/v1/`) | **FORBIDDEN** to MPSC, `exam-ready-us`, and `hingolihubapp` (Hingoli Connect) |
| `examready_ind_raw` | ExamReady IND Raw Staging | `omwaman1/exam-ready-ind` (`db/schema_raw.sql`) ingestion/staging only | **AIR-GAPPED** from `examready_ind_v1`; **FORBIDDEN** to MPSC, `exam-ready-us`, and `hingolihubapp` |
| `hingoliconnect_v1` | **Hingoli Connect** (`omwaman1/HINGOLIHUBAPP`) | `omwaman1/HINGOLIHUBAPP` (`db/schema_prod.sql`, `/var/www/hingoliconnect/api/v1/`) | **FORBIDDEN** to MPSC, `exam-ready-us`, and `exam-ready-ind` |

### 1.2 Systemd Services & Reserved Ports (`ss -tlnp` Verified)
| Service / Process | Listening Address & Port | Purpose | Non-Disturbance Rule |
| :--- | :--- | :--- | :--- |
| `mysql.service` | `0.0.0.0:29333`, `0.0.0.0:33060` | Shared Production MySQL | Leave `>= 3 GiB` RAM free; never run heavy local builds or unguarded restarts |
| `nginx.service` | `0.0.0.0:80`, `0.0.0.0:443` | Reverse proxy & TLS (`mpscabhyas.in`, `/hingoliconnect/api/v1/`) | Always run `nginx -t` before `reload`; never modify `/api/v3/` or sibling blocks |
| `php8.3-fpm.service` | FastCGI Unix socket | PHP 8.3 backend (`mpscabhyas.in`, `/practice/`, `/hingoliconnect/api/v1/`) | Validate `php8.3 -l` before reloading |
| `mpsc-health-collector.service` | `127.0.0.1:8765` | 24/7 MPSC telemetry collector (`/opt/mpsc-health/`) | **FORBIDDEN** to ExamReady and Hingoli Connect tasks |
| `antigravity-portal.service` | `127.0.0.1:8790` | Cloud Antigravity Web Portal (`/opt/antigravity-portal/`) | Never touch during app/web tasks |
| `antigravity-ttyd.service` | `127.0.0.1:8791` | Persistent web terminal (`tmux: agy`) | Do not kill or rebind port `8791` |
| `antigravity-code-server.service` | `127.0.0.1:8792` (**disabled at boot**) | On-demand VS Code IDE (`1,200 MiB` RAM guard) | Leave disabled at boot; stop after use |

### 1.3 Disk Directories & Active Repositories
- `/home/ubuntu/projects/mpscabhyasacademy` — `omwaman1/mpscabhyasacademy` (`dev-v2`)
- `/home/ubuntu/projects/exam-ready-us` — `omwaman1/exam-ready-us` (`main`)
- `/home/ubuntu/projects/exam-ready-ind` — `omwaman1/exam-ready-ind` (`main`)
- `/home/ubuntu/projects/hingolihubapp` — **Hingoli Connect** (`omwaman1/HINGOLIHUBAPP`, `main`)
- `/var/www/hingoliconnect/api/v1/` — Hingoli Connect PHP 8.3 API v1 (`secrets.php` outside web root at `/var/www/hingoliconnect/secrets.php`)
- `/var/www/mpscabhyas.in/html/`, `/var/www/raw_practice_panel/`, `/opt/mpsc-health/`, `/opt/antigravity-portal/` **(MPSC/Portal infra — FORBIDDEN to Hingoli Connect & ExamReady tasks)**

---

## 2. Per-Project Allowed vs Forbidden Targets

| Project | Allowed Scope | Strictly Forbidden Targets |
| :--- | :--- | :--- |
| **MPSC Student + Web** (`mpscabhyasacademy` `app/`, `web/`) | `mpscabhyas_v3`, `web/api/v4/`, `backend/api/v4/`, `/var/www/mpscabhyas.in/html/` | `examready_*`, `hingoliconnect_v1`, `raw_database`, `marketing` (unless tasked), `web/api/v3/`, `backend/api/v3/`, `/var/www/raw_practice_panel/`, `/var/www/hingoliconnect/`, `/opt/antigravity-portal/` |
| **MPSC Admin App** (`whatsapp_proxy/`) | `:whatsapp_proxy`, `web/api/v4/whatsapp_proxy_api.php`, `admin_server_health.php`, `mpsc-health-collector` | `examready_*`, `hingoliconnect_v1`, `raw_database`, `web/api/v3/`, `backend/api/v3/`, `/var/www/raw_practice_panel/`, `/var/www/hingoliconnect/`, `/opt/antigravity-portal/`, Student `latest` tag |
| **ExamReady US** (`exam-ready-us`) | `examready_v1`, `examready_us_raw`, `goexamready.com` (`web/`), `/home/ubuntu/projects/exam-ready-us` | `mpscabhyas_v3`, `raw_database`, `marketing`, `examready_ind_*`, `hingoliconnect_v1`, `/var/www/*`, `/opt/*`, `/etc/nginx/sites-enabled/mpscabhyas.in` |
| **ExamReady IND** (`exam-ready-ind`) | `examready_ind_v1`, `examready_ind_raw`, `goexamready.com/ind/` (`web/`), `/home/ubuntu/projects/exam-ready-ind` | `mpscabhyas_v3`, `raw_database`, `marketing`, `examready_v1`, `examready_us_raw`, `hingoliconnect_v1`, `/var/www/*`, `/opt/*`, `/etc/nginx/sites-enabled/mpscabhyas.in` |
| **Hingoli Connect** (`HINGOLIHUBAPP`) | `hingoliconnect_v1`, `/var/www/hingoliconnect/`, `web/api/v1/`, `/home/ubuntu/projects/hingolihubapp` | `mpscabhyas_v3`, `raw_database`, `marketing`, `examready_*`, `/var/www/mpscabhyas.in/html/`, `/var/www/raw_practice_panel/`, `/opt/mpsc-health/`, `/opt/antigravity-portal/` |

---

## 3. Shared VPS Safety Rules (Mandatory for ALL Projects)

1. **NEVER run `./gradlew` on the Oracle ARM64 VPS:** With `~11 GiB` RAM and `0 B` swap shared with live `mysql.service`, Gradle/Kotlin daemons risk OOM-killing production MySQL. Always build & verify Android via GitHub Actions CI + `python3 scripts/ci_watch.py --watch`.
2. **Never Bind Reserved Ports:** Ports `80`, `443`, `8765`, `8790`, `8791`, `8792`, `29333`, and `33060` are permanently reserved.
3. **Guard Service Restarts:** Never restart `mysql`, `nginx`, or `php8.3-fpm` casually; run `nginx -t` / `php8.3 -l` first and verify sibling endpoints (`/`, `/practice/`, `/antigravity/`, `/api/v3/get_app_config.php`, `/hingoliconnect/api/v1/health.php`) remain `HTTP 200`.
4. **Memory Headroom (`>= 3 GiB` Available RAM):** Leave at least `3 GiB` RAM available on the Oracle VPS at all times.
5. **Isolated Git Releases:** `omwaman1/mpscabhyasacademy` (`v*`/`latest`, `admin-v*`), `omwaman1/exam-ready-us` (`v*`/`latest`), `omwaman1/exam-ready-ind` (`v*`/`latest`), and `omwaman1/HINGOLIHUBAPP` (`connect-v*`, `delivery-v*`, `sms-v*`) use strictly separate tags/repositories.
