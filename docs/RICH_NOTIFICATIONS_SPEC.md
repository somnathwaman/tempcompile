# Hingoli Connect — Rich Notification Templates Spec (9 Templates)

Shared renderer in `:core` (`com.hingoli.core.notifications.RichNotificationRenderer`), used automatically by both **Hingoli Connect** (`ChatMessagingService`) and **Hingoli Connect Partner** (`PartnerFirebaseMessagingService`).

## Admin Endpoint

`POST https://hingoliconnect.in/api/v1/admin/notifications/send-rich`
Header: `X-Admin-Key: <admin_api_key from /var/www/hingoliconnect/secrets.php>`

Top-level fields:
- `audience`: `"connect" | "partner" | "all"`
- Optional filters: `user_ids` (`[1,2]`), `partner_ids` (`[17,18]`), `partner_role` (`"auto_rider"`), or `tokens` (`["..."]`)
- `dry_run`: `true` to validate and inspect the FCM `data` payload without sending
- `notification`: payload object below (or place fields directly at top level)

## Common Fields (Supported by All 9 Templates)

| Field | Type | Notes |
|---|---|---|
| `template` | string | One of the 9 template names below (case-insensitive) |
| `title_html` / `title` | string | Supports HTML (`<b>`, `<i>`, `<font color="#...">`) |
| `body_html` / `body` | string | Supports HTML |
| `badge_text` | string | Optional pill badge (e.g. `"FLASH"`, `"NEW"`, `"ALERT"`) |
| `badge_color` | hex | e.g. `"#EA580C"` |
| `accent_color` | hex | Used for primary CTA button, stripe, progress bar, small icon tint |
| `banner_url` | URL | Optional HTTPS image (`4s` timeout, graceful fallback if unavailable) |
| `deep_link` | string | Opened when tapping the card body (e.g. `hingoliconnect://...`) |
| `countdown_seconds` | int | Live `<Chronometer>` duration from receipt (or `countdown_end_ms` / `countdown_end_sec`) |
| `timer_label` | string | Optional prefix (`"Ends in"`, `"ETA"`, `"Expires"`, `"Deal ends"`) |
| `action_1_label` / `action_2_label` | string | Up to 2 CTA buttons |
| `action_1_type` / `action_2_type` | string | `"deep_link"`, `"url"`, `"copy_code"`, `"call"`, `"dismiss"` |
| `action_1_value` / `action_2_value` | string | Route URI, HTTPS URL, coupon code, phone digits, or empty for `"dismiss"` |

## All 9 Templates & Specific Fields

1. **`STANDARD`** — Native `BigTextStyle` or `BigPictureStyle` (`banner_url`) + 1–2 action buttons.
2. **`COUNTDOWN_CARD`** — Badge + HTML title/body + live `<Chronometer>` countdown pill + optional `banner_url` + 1–2 CTAs.
3. **`PROMO_HERO`** — Full-width hero `banner_url` with floating badge + HTML title/body + optional timer + 1–2 CTAs.
4. **`ALERT_HIGHLIGHT`** — Vertical `accent_color` bar + badge + HTML headline/body + optional thumbnail & timer + 1–2 CTAs.
5. **`INBOX_LIST`** — `inbox_lines`: array of up to **7 HTML-formatted strings** (or `line_1`..`line_7`) + optional `inbox_summary`.
6. **`FLASH_DEAL`** — Product thumbnail (`banner_url`) + `% OFF` badge + `old_price` (strikethrough) + `new_price` + live `<Chronometer>` timer.
7. **`COUPON_DROP`** — Dashed coupon box showing `coupon_code` + expiry timer + typically `"Copy Code"` (`action_1_type: "copy_code"`) & `"Shop Now"` CTA.
8. **`PROGRESS_TRACKER`** — `progress_percent` (`0`–`100`) + `progress_stage` label + horizontal `ProgressBar` + live ETA `<Chronometer>`.
9. **`PHOTO_STRIP`** — `image_urls`: array of up to **3 HTTPS thumbnail URLs** rendered side-by-side + HTML title/body + 1–2 CTAs.

## Example Request (`COUPON_DROP`)

```json
{
  "audience": "connect",
  "dry_run": true,
  "notification": {
    "template": "COUPON_DROP",
    "badge_text": "LIMITED",
    "badge_color": "#EA580C",
    "accent_color": "#059669",
    "title_html": "<b>₹50 OFF</b> on Hingoli Bazaar",
    "body_html": "Apply coupon at checkout on orders above <b>₹299</b>.",
    "coupon_code": "HINGOLI50",
    "countdown_seconds": 7200,
    "action_1_label": "Copy Code",
    "action_1_type": "copy_code",
    "action_1_value": "HINGOLI50",
    "action_2_label": "Shop Now",
    "action_2_type": "deep_link",
    "action_2_value": "hingoliconnect://market"
  }
}
```
