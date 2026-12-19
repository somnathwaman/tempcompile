#!/usr/bin/env python3
"""Automatically sync the latest Hingoli Connect & Partner APKs from GitHub Releases
into /var/www/userdrop/uploads/, atomically removing older APKs for each app.

Safety guarantees:
- Zero secrets stored in this script or repo (reads token via `git credential fill` or GITHUB_TOKEN).
- Uses GitHub ETag caching (If-None-Match -> 304 Not Modified) so 2-minute polling costs 0 rate-limit points when idle.
- Strict per-app regex (`HingoliConnect-v*.apk` vs `HingoliConnectPartner-v*.apk`); NEVER touches other UserDrop files.
- Downloads to temp + validates APK ZIP signature before replacing, then deletes old versions ONLY after the new file is live.
- File lock prevents concurrent runs.
"""

from __future__ import annotations

import argparse
import fcntl
import json
import os
import re
import subprocess
import sys
import tempfile
import urllib.error
import urllib.request
from pathlib import Path
from typing import Any

REPO = "omwaman1/HINGOLIHUBAPP"
DEFAULT_TARGET_DIR = Path("/var/www/userdrop/uploads")
DEFAULT_STATE_FILE = Path.home() / ".local" / "state" / "hc_userdrop_sync.json"
LOCK_FILE = Path("/tmp/hc_userdrop_sync.lock")
MIN_APK_BYTES = 1_000_000

APP_SPECS = [
    {
        "key": "connect",
        "tag_prefixes": ("connect-v", "hub-v"),
        "asset_prefix": "HingoliConnect-",
        "cleanup_regex": re.compile(r"^HingoliConnect-v[0-9][A-Za-z0-9._-]*\.apk$"),
    },
    {
        "key": "partner",
        "tag_prefixes": ("partner-v", "delivery-v"),
        "asset_prefix": "HingoliConnectPartner-",
        "cleanup_regex": re.compile(r"^HingoliConnectPartner-v[0-9][A-Za-z0-9._-]*\.apk$"),
    },
]


def get_github_token() -> str:
    env_tok = os.environ.get("GITHUB_TOKEN", "").strip()
    if env_tok:
        return env_tok
    try:
        out = subprocess.check_output(
            ["git", "credential", "fill"],
            input="protocol=https\nhost=github.com\n\n",
            text=True,
            stderr=subprocess.DEVNULL,
            timeout=10,
        )
        for line in out.splitlines():
            if line.startswith("password="):
                return line.split("=", 1)[1].strip()
    except Exception:
        pass
    return ""


def normalize_apk_name(name: str) -> str:
    # Avoid double suffixes like HingoliConnect-v1.0.16-debug-debug.apk
    return re.sub(r"-(debug|release)-\1\.apk$", r"-\1.apk", name)


def load_state(path: Path) -> dict[str, Any]:
    if not path.is_file():
        return {"apps": {}}
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except Exception:
        return {"apps": {}}


def save_state(path: Path, state: dict[str, Any]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(".tmp")
    tmp.write_text(json.dumps(state, indent=2) + "\n", encoding="utf-8")
    tmp.replace(path)


def fetch_releases(token: str, etag: str | None) -> tuple[list[dict[str, Any]] | None, str | None]:
    url = f"https://api.github.com/repos/{REPO}/releases?per_page=100"
    headers = {
        "Accept": "application/vnd.github+json",
        "User-Agent": "hc-userdrop-sync/1.0",
    }
    if token:
        headers["Authorization"] = f"Bearer {token}"
    if etag:
        headers["If-None-Match"] = etag

    req = urllib.request.Request(url, headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=20) as resp:
            new_etag = resp.headers.get("ETag")
            data = json.loads(resp.read().decode("utf-8"))
            return data, new_etag
    except urllib.error.HTTPError as e:
        if e.code == 304:
            return None, etag
        raise


def pick_latest_apk_asset(releases: list[dict[str, Any]], spec: dict[str, Any]) -> tuple[dict[str, Any], dict[str, Any]] | None:
    candidates = [
        r for r in releases
        if not r.get("draft", False)
        and any(str(r.get("tag_name", "")).startswith(p) for p in spec["tag_prefixes"])
    ]
    candidates.sort(key=lambda r: r.get("published_at") or r.get("created_at") or "", reverse=True)

    for rel in candidates:
        apks = [
            a for a in rel.get("assets", [])
            if str(a.get("name", "")).startswith(spec["asset_prefix"])
            and str(a.get("name", "")).endswith(".apk")
        ]
        if not apks:
            continue
        # Prefer signed release APK when a release tag ships both debug & release APKs
        rel_apks = [a for a in apks if a["name"].endswith("-release.apk")]
        chosen = rel_apks[0] if rel_apks else apks[0]
        return rel, chosen
    return None


def download_and_verify(asset_id: int, token: str, dest: Path) -> None:
    url = f"https://api.github.com/repos/{REPO}/releases/assets/{asset_id}"
    cmd = ["curl", "-sSL", "--fail", "--retry", "2", "-H", "Accept: application/octet-stream"]
    if token:
        cmd.extend(["-H", f"Authorization: Bearer {token}"])
    cmd.extend(["-o", str(dest), url])
    subprocess.check_call(cmd, timeout=180)

    size = dest.stat().st_size
    if size < MIN_APK_BYTES:
        raise RuntimeError(f"Downloaded APK too small ({size} bytes)")
    with dest.open("rb") as f:
        magic = f.read(4)
    if magic != b"PK\x03\x04":
        raise RuntimeError(f"Invalid APK ZIP header: {magic!r}")


def install_and_cleanup(tmp_apk: Path, target_dir: Path, clean_name: str, cleanup_regex: re.Pattern[str], dry_run: bool) -> list[str]:
    final_path = target_dir / clean_name
    removed: list[str] = []
    old_files = [
        p for p in target_dir.iterdir()
        if p.is_file() and cleanup_regex.match(p.name) and p.name != clean_name
    ]

    if dry_run:
        print(f"[DRY-RUN] Would install {final_path} and remove {[p.name for p in old_files]}")
        return [p.name for p in old_files]

    use_sudo = not os.access(target_dir, os.W_OK)
    stage_path = target_dir / f".tmp_{clean_name}"

    if use_sudo:
        subprocess.check_call(["sudo", "-n", "cp", str(tmp_apk), str(stage_path)])
        subprocess.check_call(["sudo", "-n", "chown", "www-data:ubuntu", str(stage_path)])
        subprocess.check_call(["sudo", "-n", "chmod", "644", str(stage_path)])
        subprocess.check_call(["sudo", "-n", "mv", "-f", str(stage_path), str(final_path)])
    else:
        import shutil
        shutil.copy2(tmp_apk, stage_path)
        os.chmod(stage_path, 0o644)
        stage_path.replace(final_path)

    for old in old_files:
        if use_sudo:
            subprocess.check_call(["sudo", "-n", "rm", "-f", str(old)])
        else:
            old.unlink(missing_ok=True)
        removed.append(old.name)

    return removed


def main() -> int:
    parser = argparse.ArgumentParser(description="Auto-sync latest Hingoli Connect & Partner APKs to UserDrop")
    parser.add_argument("--target-dir", type=Path, default=DEFAULT_TARGET_DIR)
    parser.add_argument("--state-file", type=Path, default=DEFAULT_STATE_FILE)
    parser.add_argument("--force", action="store_true", help="Ignore ETag and re-check/cleanup even if asset ID matches")
    parser.add_argument("--dry-run", action="store_true", help="Preview actions without modifying UserDrop")
    args = parser.parse_args()

    LOCK_FILE.parent.mkdir(parents=True, exist_ok=True)
    with LOCK_FILE.open("w") as lock_fp:
        try:
            fcntl.flock(lock_fp.fileno(), fcntl.LOCK_EX | fcntl.LOCK_NB)
        except BlockingIOError:
            return 0

        if not args.target_dir.is_dir():
            print(f"[ERROR] Target directory missing: {args.target_dir}", file=sys.stderr)
            return 1

        token = get_github_token()
        if not token:
            print("[ERROR] No GitHub token available from GITHUB_TOKEN or git credential fill", file=sys.stderr)
            return 1

        state = load_state(args.state_file)
        apps_state = state.setdefault("apps", {})
        etag = None if args.force else state.get("etag")

        releases, new_etag = fetch_releases(token, etag)
        if releases is None:
            # 304 Not Modified — nothing changed on GitHub
            return 0

        changed = False
        for spec in APP_SPECS:
            picked = pick_latest_apk_asset(releases, spec)
            if not picked:
                continue
            rel, asset = picked
            asset_id = int(asset["id"])
            tag_name = str(rel["tag_name"])
            clean_name = normalize_apk_name(str(asset["name"]))
            final_path = args.target_dir / clean_name

            prev = apps_state.get(spec["key"], {})
            old_leftovers = [
                p for p in args.target_dir.iterdir()
                if p.is_file() and spec["cleanup_regex"].match(p.name) and p.name != clean_name
            ]
            already_synced = (
                prev.get("asset_id") == asset_id
                and prev.get("filename") == clean_name
                and final_path.is_file()
                and final_path.stat().st_size == int(asset.get("size", 0))
            )

            if already_synced and not old_leftovers and not args.force:
                continue

            if already_synced and old_leftovers:
                # Only remove stale older versions
                use_sudo = not os.access(args.target_dir, os.W_OK)
                for old in old_leftovers:
                    if args.dry_run:
                        print(f"[DRY-RUN] Would remove stale {old.name}")
                    else:
                        if use_sudo:
                            subprocess.check_call(["sudo", "-n", "rm", "-f", str(old)])
                        else:
                            old.unlink(missing_ok=True)
                        print(f"[CLEANED] {spec['key']}: removed old {old.name}")
                changed = True
                continue

            print(f"[SYNC] {spec['key']}: {tag_name} -> {clean_name} (asset {asset_id}, {asset.get('size', 0)} bytes)")
            with tempfile.TemporaryDirectory(prefix="hc_sync_") as td:
                tmp_apk = Path(td) / clean_name
                if args.dry_run:
                    install_and_cleanup(tmp_apk, args.target_dir, clean_name, spec["cleanup_regex"], dry_run=True)
                    continue
                download_and_verify(asset_id, token, tmp_apk)
                removed = install_and_cleanup(tmp_apk, args.target_dir, clean_name, spec["cleanup_regex"], dry_run=False)
                apps_state[spec["key"]] = {
                    "tag": tag_name,
                    "asset_id": asset_id,
                    "filename": clean_name,
                    "size": int(asset.get("size", 0)),
                }
                changed = True
                print(f"[OK] {spec['key']}: live at {final_path}; removed old={removed}")

        if new_etag:
            state["etag"] = new_etag
        if not args.dry_run and (changed or new_etag != etag):
            save_state(args.state_file, state)

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
