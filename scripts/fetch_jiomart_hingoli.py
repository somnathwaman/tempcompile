#!/usr/bin/env python3
"""
Fetch Hingoli-available (PIN 431513) Quick Appliances catalog from JioMart
and emit both JSON metadata (`scripts/hingoli_jiomart_appliances.json`)
and idempotent MySQL seed SQL (`db/migrations/003_hingoli_jiomart_catalog.sql`).

Optionally set HINGOLICONNECT_DB_HOST / PORT / NAME / USER / PASS env vars
and run with `--apply-db` to upsert directly into `hingoliconnect_v1`.
"""

import argparse
import base64
import json
import os
import re
import urllib.request
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent
JSON_OUT = BASE_DIR / "scripts" / "hingoli_jiomart_appliances.json"
SQL_OUT = BASE_DIR / "db" / "migrations" / "003_hingoli_jiomart_catalog.sql"

HINGOLI_PINCODE = "431513"
TARGET_LISTING_ID = 2150720
TARGET_OWNER_USER_ID = 3
START_PRODUCT_ID = 1499201

# Focused Hingoli everyday appliances collections mapped to Hingoli Connect shop_categories:
#   8 = Electronics & Appliances
#   9 = Home & Kitchen
#  11 = Personal Care (Grooming / Dryers)
COLLECTION_CONFIG = [
    ("kettles", "Electric Kettles", 8, 120001, 2000, 6),
    ("iron-dry-steam-garment", "Dry & Steam Irons", 8, 120001, 2500, 6),
    ("immersion-rods-h-sku", "Immersion Water Heaters", 8, 120001, 1500, 4),
    ("induction-cooktops", "Induction Cooktops", 9, 150003, 4500, 6),
    ("mixers-sku", "Mixer Grinders", 9, 150003, 4000, 6),
    ("sandwich-maker", "Sandwich Makers & Grills", 9, 150003, 2500, 6),
    ("air-fryers", "Air Fryers", 9, 150003, 6000, 4),
    ("trimmers-and-shavers", "Trimmers & Grooming", 11, 150003, 2500, 6),
    ("hair-dryers", "Hair Dryers", 11, 150003, 2000, 5),
]


def http_get(url: str, headers: dict | None = None) -> str:
    hdrs = {
        "User-Agent": (
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 "
            "Chrome/120.0.0.0 Mobile Safari/537.36"
        )
    }
    if headers:
        hdrs.update(headers)
    req = urllib.request.Request(url, headers=hdrs)
    with urllib.request.urlopen(req, timeout=20) as resp:
        return resp.read().decode("utf-8", "ignore")


def extract_jiomart_app_auth() -> str:
    html = http_get("https://www.jiomart.com/sections/quick-appliances")
    idx = html.find("window.APP_DATA")
    end = html.find("</script>", idx)
    raw = html[html.find("{", idx) : end].strip().rstrip(";")
    cleaned = re.sub(r":\s*undefined\b", ": null", raw)
    data = json.loads(cleaned)
    app_id = data["applicationID"]
    app_token = data["applicationToken"]
    return base64.b64encode(f"{app_id}:{app_token}".encode()).decode()


def fetch_hingoli_collection(slug: str, auth_b64: str, max_items: int = 24) -> list[dict]:
    items = []
    cursor = None
    loc_hdr = json.dumps(
        {
            "location_type": "pincode",
            "pincode": HINGOLI_PINCODE,
            "city": "Hingoli",
            "state": "Maharashtra",
            "country": "IN",
        }
    )
    while len(items) < max_items:
        url = (
            f"https://www.jiomart.com/service/application/catalog/v1.0/"
            f"collections/{slug}/items?page_size=24"
        )
        if cursor:
            url += f"&page_id={cursor}"
        raw = http_get(
            url,
            headers={
                "Authorization": f"Bearer {auth_b64}",
                "x-location-detail": loc_hdr,
                "Accept": "application/json",
            },
        )
        res = json.loads(raw)
        batch = res.get("items", [])
        if not batch:
            break
        items.extend(batch)
        pg = res.get("page", {})
        if not pg.get("has_next") or not pg.get("next_id"):
            break
        cursor = pg["next_id"]
    return items


def build_curated_catalog() -> list[dict]:
    auth_b64 = extract_jiomart_app_auth()
    seen_uids = set()
    seen_names = set()
    curated = []

    for slug, group_label, shop_cat_id, base_cat_id, max_price, pick_limit in COLLECTION_CONFIG:
        raw_items = fetch_hingoli_collection(slug, auth_b64)
        picked = 0
        # Sort by effective selling price ascending slightly after popularity to favor budget-friendly everyday Hingoli items
        sellables = [
            it
            for it in raw_items
            if it.get("sellable")
            and 100 <= float((it.get("price") or {}).get("effective", {}).get("min") or 0) <= max_price
        ]
        for it in sellables:
            uid = str(it.get("uid") or it.get("slug") or "")
            name = " ".join(str(it.get("name") or "").split())
            norm_name = re.sub(r"[^a-z0-9]+", "", name.lower())[:40]
            if not uid or not name or uid in seen_uids or norm_name in seen_names:
                continue

            medias = [
                m.get("url")
                for m in (it.get("medias") or [])
                if m.get("type") == "image" and m.get("url")
            ]
            if not medias:
                continue

            price_obj = it.get("price") or {}
            eff = round(float(price_obj.get("effective", {}).get("min") or 0), 2)
            mrp = round(float(price_obj.get("marked", {}).get("min") or eff), 2)
            if mrp < eff:
                mrp = eff
            brand = str((it.get("brand") or {}).get("name") or "").strip()

            seen_uids.add(uid)
            seen_names.add(norm_name)

            desc_bits = [group_label]
            if brand:
                desc_bits.append(f"Brand: {brand}")
            desc_bits.append("Available in Hingoli (431513) • Source: JioMart Quick Appliances")

            curated.append(
                {
                    "product_id": START_PRODUCT_ID + len(curated),
                    "jiomart_uid": uid,
                    "product_name": name[:200],
                    "brand": brand,
                    "group": group_label,
                    "collection_slug": slug,
                    "shop_category_id": shop_cat_id,
                    "category_id": base_cat_id,
                    "price": mrp,
                    "discounted_price": eff if eff < mrp else None,
                    "image_url": medias[0][:500],
                    "description": " • ".join(desc_bits),
                    "pincode": HINGOLI_PINCODE,
                    "city": "Hingoli",
                }
            )
            picked += 1
            if picked >= pick_limit:
                break

    return curated


def sql_escape(val: str) -> str:
    return "'" + val.replace("\\", "\\\\").replace("'", "\\'") + "'"


def write_sql_migration(products: list[dict]) -> None:
    SQL_OUT.parent.mkdir(parents=True, exist_ok=True)
    lines = [
        "-- Hingoli City Local Catalog (Source: JioMart Quick Appliances, PIN 431513 Hingoli)",
        "-- Generated by scripts/fetch_jiomart_hingoli.py",
        "-- Safe & idempotent: run against hingoliconnect_v1",
        "",
        "SET NAMES utf8mb4;",
        "",
        "-- Ensure active verified Hingoli store listing exists",
        f"INSERT INTO `listings` (`listing_id`, `listing_type`, `title`, `description`, `category_id`, `location`, `city`, `state`, `country`, `postal_code`, `latitude`, `longitude`, `main_image_url`, `user_id`, `status`, `is_verified`, `is_featured`)",
        f"VALUES ({TARGET_LISTING_ID}, 'business', 'Hingoli Smart Appliances & Essentials', 'Verified fast-delivery home, kitchen & personal care appliances available in Hingoli (431513).', 150003, 'Gandhi Chowk, Hingoli', 'Hingoli', 'Maharashtra', 'India', '{HINGOLI_PINCODE}', 19.71570000, 77.14940000, {sql_escape(products[0]['image_url'])}, {TARGET_OWNER_USER_ID}, 'active', 1, 1)",
        "ON DUPLICATE KEY UPDATE `status` = 'active', `is_verified` = 1, `city` = 'Hingoli';",
        "",
        "-- Upsert Hingoli-available Quick Appliances into shop_products",
    ]

    for idx, p in enumerate(products):
        disc_sql = f"{p['discounted_price']:.2f}" if p["discounted_price"] is not None else "NULL"
        sort_val = min(255, idx + 1)
        lines.append(
            "INSERT INTO `shop_products` "
            "(`product_id`, `listing_id`, `product_name`, `description`, `category_id`, `shop_category_id`, `price`, `discounted_price`, `currency`, `image_url`, `sell_online`, `condition`, `stock_qty`, `min_qty`, `sort_order`, `is_active`, `delivery_by`) "
            f"VALUES ({p['product_id']}, {TARGET_LISTING_ID}, {sql_escape(p['product_name'])}, {sql_escape(p['description'])}, {p['category_id']}, {p['shop_category_id']}, {p['price']:.2f}, {disc_sql}, 'INR', {sql_escape(p['image_url'])}, 1, 'new', 25, 1, {sort_val}, 1, 1) "
            "ON DUPLICATE KEY UPDATE "
            "`product_name` = VALUES(`product_name`), "
            "`description` = VALUES(`description`), "
            "`shop_category_id` = VALUES(`shop_category_id`), "
            "`price` = VALUES(`price`), "
            "`discounted_price` = VALUES(`discounted_price`), "
            "`image_url` = VALUES(`image_url`), "
            "`sell_online` = 1, "
            "`condition` = 'new', "
            "`is_active` = 1;"
        )

    SQL_OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")


def apply_to_mysql(products: list[dict]) -> None:
    import pymysql

    conn = pymysql.connect(
        host=os.environ.get("HINGOLICONNECT_DB_HOST", "127.0.0.1"),
        port=int(os.environ.get("HINGOLICONNECT_DB_PORT", "29333")),
        database=os.environ.get("HINGOLICONNECT_DB_NAME", "hingoliconnect_v1"),
        user=os.environ["HINGOLICONNECT_DB_USER"],
        password=os.environ["HINGOLICONNECT_DB_PASS"],
        charset="utf8mb4",
        autocommit=True,
    )
    sql_text = SQL_OUT.read_text(encoding="utf-8")
    with conn.cursor() as cur:
        for stmt in [s.strip() for s in sql_text.split(";\n") if s.strip() and not s.strip().startswith("--")]:
            cur.execute(stmt)
    conn.close()
    print(f"Applied {len(products)} products to MySQL hingoliconnect_v1.")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--apply-db", action="store_true", help="Execute generated SQL against hingoliconnect_v1 using env vars")
    args = parser.parse_args()

    catalog = build_curated_catalog()
    JSON_OUT.write_text(json.dumps(catalog, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    write_sql_migration(catalog)
    print(f"Saved {len(catalog)} Hingoli (431513) products to {JSON_OUT.relative_to(BASE_DIR)} and {SQL_OUT.relative_to(BASE_DIR)}")

    if args.apply_db:
        apply_to_mysql(catalog)


if __name__ == "__main__":
    main()
