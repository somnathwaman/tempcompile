#!/usr/bin/env python3
"""
Antigravity Live GitHub Actions CI Watcher & Compiler Error Extractor.

Monitors GitHub Actions workflow runs for the active repository, optionally triggers
`workflow_dispatch`, streams job/step status until completion, and automatically
downloads & extracts concise compiler/Gradle error blocks on failure.

Zero external dependencies (Python 3.8+ standard library only).
Never logs, prints, or stores GitHub authentication tokens.
"""

from __future__ import annotations

import argparse
import json
import os
import re
import subprocess
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from datetime import datetime, timedelta, timezone
from typing import Any, Dict, List, Optional, Tuple


API_BASE = "https://api.github.com"
ANSI_RE = re.compile(r"\x1b\[[0-9;]*[A-Za-z]")
GH_TS_RE = re.compile(r"^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?Z\s?")

ERROR_PATTERNS = [
    re.compile(r"^e:\s*(?:file://)?.*", re.IGNORECASE),
    re.compile(r"^.*\.kt:\d+(?::\d+)?:\s*(?:error|warning):.*", re.IGNORECASE),
    re.compile(r"^.*\.java:\d+:\s*error:.*"),
    re.compile(r"^>\s*Task\s+:[^\s]+\s+FAILED"),
    re.compile(r"^FAILURE:\s+Build failed with an exception\."),
    re.compile(r"^\*\s+What went wrong:"),
    re.compile(r"^\*\s+Exception is:"),
    re.compile(r"^Execution failed for task\s+'[^']+'\.?"),
    re.compile(r"^Caused by:\s+.*"),
    re.compile(r"^AAPT:\s+error:.*", re.IGNORECASE),
    re.compile(r"^ERROR:\s+.*"),
    re.compile(r"^error:\s+.*", re.IGNORECASE),
    re.compile(r"^##\[error\].*"),
    re.compile(r"^::error(?:\s+[^:]*)?::.*"),
    re.compile(r"^\[ERROR\]\s+.*"),
    re.compile(r"^>.*(?:compilation error|Could not resolve|Manifest merger failed|Duplicate class).*"),
]

CONTINUATION_RE = re.compile(
    r"^(?:\s{2,}|\s*\^|\s*>\s+|Caused by:|at\s+[a-zA-Z0-9_.$]+|e:\s|w:\s)"
)


class NoAuthRedirectHandler(urllib.request.HTTPRedirectHandler):
    """Strip Authorization header when following cross-origin log redirects (e.g. Azure Blob SAS)."""

    def redirect_request(self, req, fp, code, msg, headers, newurl):
        new_req = super().redirect_request(req, fp, code, msg, headers, newurl)
        if new_req is not None:
            parsed = urllib.parse.urlparse(newurl)
            if parsed.netloc and parsed.netloc.lower() != "api.github.com":
                new_req.remove_header("Authorization")
                new_req.remove_header("X-GitHub-Api-Version")
                new_req.remove_header("Accept")
        return new_req


_OPENER = urllib.request.build_opener(NoAuthRedirectHandler())


def _run_cmd(args: List[str], stdin_text: Optional[str] = None) -> Tuple[int, str]:
    try:
        proc = subprocess.run(
            args,
            input=stdin_text,
            capture_output=True,
            text=True,
            encoding="utf-8",
            errors="replace",
            timeout=15,
            check=False,
        )
        return proc.returncode, proc.stdout.strip()
    except (OSError, subprocess.SubprocessError):
        return 1, ""


def detect_repo_and_git_meta() -> Tuple[Optional[str], Optional[str], Optional[str]]:
    rc, remote_url = _run_cmd(["git", "remote", "get-url", "origin"])
    repo: Optional[str] = None
    if rc == 0 and remote_url:
        m = re.search(r"github\.com[:/]([^/]+/[^/\s]+?)(?:\.git)?/?$", remote_url)
        if m:
            repo = m.group(1)
            if repo.endswith(".git"):
                repo = repo[:-4]
    _, branch = _run_cmd(["git", "rev-parse", "--abbrev-ref", "HEAD"])
    _, sha = _run_cmd(["git", "rev-parse", "HEAD"])
    return repo, (branch or None), (sha or None)


def resolve_github_token() -> Optional[str]:
    """Resolve GitHub token in-memory cleanly without logging or storing it."""
    for env_key in ("GH_TOKEN", "GITHUB_TOKEN"):
        val = os.environ.get(env_key, "").strip()
        if val:
            return val

    rc, gh_tok = _run_cmd(["gh", "auth", "token"])
    if rc == 0 and gh_tok:
        return gh_tok.splitlines()[0].strip()

    rc, remote_url = _run_cmd(["git", "remote", "get-url", "origin"])
    if rc == 0 and remote_url:
        m = re.match(r"^https?://(?:[^:@/]+:)?([^@/]+)@github\.com/", remote_url)
        if m:
            return urllib.parse.unquote(m.group(1))

    rc, cred_out = _run_cmd(
        ["git", "credential", "fill"],
        stdin_text="protocol=https\nhost=github.com\n\n",
    )
    if rc == 0 and cred_out:
        for line in cred_out.splitlines():
            if line.startswith("password="):
                pw = line.split("=", 1)[1].strip()
                if pw:
                    return pw
    return None


def gh_request(
    path: str,
    token: str,
    method: str = "GET",
    payload: Optional[Dict[str, Any]] = None,
    accept: str = "application/vnd.github+json",
    as_bytes: bool = False,
) -> Tuple[int, Any]:
    url = path if path.startswith("http") else f"{API_BASE}{path}"
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    headers = {
        "Authorization": f"Bearer {token}",
        "Accept": accept,
        "X-GitHub-Api-Version": "2022-11-28",
        "User-Agent": "antigravity-ci-watch/1.0",
    }
    if data is not None:
        headers["Content-Type"] = "application/json"

    last_err: Optional[Exception] = None
    for attempt in range(4):
        req = urllib.request.Request(url, data=data, headers=headers, method=method)
        try:
            with _OPENER.open(req, timeout=45) as resp:
                raw = resp.read()
                if as_bytes:
                    return resp.status, raw
                if not raw:
                    return resp.status, {}
                return resp.status, json.loads(raw.decode("utf-8", errors="replace"))
        except urllib.error.HTTPError as exc:
            body_txt = exc.read().decode("utf-8", errors="replace") if exc.fp else ""
            if exc.code in (502, 503, 504) and attempt < 3:
                time.sleep(2 ** attempt)
                last_err = exc
                continue
            try:
                err_json = json.loads(body_txt) if body_txt else {}
                msg = err_json.get("message", body_txt[:300])
            except json.JSONDecodeError:
                msg = body_txt[:300]
            raise RuntimeError(f"GitHub API {method} {path} failed (HTTP {exc.code}): {msg}") from None
        except urllib.error.URLError as exc:
            last_err = exc
            if attempt < 3:
                time.sleep(2 ** attempt)
                continue
            raise RuntimeError(f"Network error requesting {path}: {exc.reason}") from None

    raise RuntimeError(f"Failed requesting {path}: {last_err}")


def parse_iso(ts: Optional[str]) -> Optional[datetime]:
    if not ts:
        return None
    try:
        return datetime.fromisoformat(ts.replace("Z", "+00:00"))
    except ValueError:
        return None


def format_duration(start_iso: Optional[str], end_iso: Optional[str]) -> str:
    s = parse_iso(start_iso)
    e = parse_iso(end_iso) or datetime.now(timezone.utc)
    if not s:
        return "?"
    secs = max(0, int((e - s).total_seconds()))
    mins, rem = divmod(secs, 60)
    return f"{mins}m{rem:02d}s" if mins else f"{rem}s"


def find_latest_run(
    repo: str,
    token: str,
    branch: Optional[str],
    sha: Optional[str],
    workflow: Optional[str],
    event: Optional[str] = None,
    created_after: Optional[datetime] = None,
) -> Optional[Dict[str, Any]]:
    params = {"per_page": "15"}
    if branch and not sha:
        params["branch"] = branch
    if sha:
        params["head_sha"] = sha
    if event:
        params["event"] = event

    qs = urllib.parse.urlencode(params)
    if workflow:
        wf_enc = urllib.parse.quote(workflow, safe="")
        endpoint = f"/repos/{repo}/actions/workflows/{wf_enc}/runs?{qs}"
    else:
        endpoint = f"/repos/{repo}/actions/runs?{qs}"

    _, data = gh_request(endpoint, token)
    runs = data.get("workflow_runs", [])
    if created_after is not None:
        filtered = []
        for r in runs:
            c_dt = parse_iso(r.get("created_at"))
            if c_dt and c_dt >= created_after:
                filtered.append(r)
        runs = filtered
    return runs[0] if runs else None


def trigger_workflow(
    repo: str,
    token: str,
    workflow: str,
    ref: str,
    inputs: Dict[str, str],
) -> None:
    wf_enc = urllib.parse.quote(workflow, safe="")
    payload: Dict[str, Any] = {"ref": ref}
    if inputs:
        payload["inputs"] = inputs
    status, _ = gh_request(
        f"/repos/{repo}/actions/workflows/{wf_enc}/dispatches",
        token,
        method="POST",
        payload=payload,
    )
    print(f"Triggered workflow '{workflow}' on '{ref}' (HTTP {status}).")


def clean_log_line(line: str) -> str:
    line = ANSI_RE.sub("", line.rstrip("\r\n"))
    line = GH_TS_RE.sub("", line)
    return line


def extract_error_blocks(raw_log: str, context_before: int = 2, context_after: int = 5) -> List[str]:
    lines = [clean_log_line(ln) for ln in raw_log.splitlines()]
    hit_ranges: List[Tuple[int, int]] = []

    i = 0
    n = len(lines)
    while i < n:
        ln = lines[i]
        if any(pat.match(ln) for pat in ERROR_PATTERNS):
            start = max(0, i - context_before)
            end = min(n - 1, i + context_after)
            j = i + 1
            while j < n and (CONTINUATION_RE.match(lines[j]) or any(pat.match(lines[j]) for pat in ERROR_PATTERNS)):
                end = max(end, min(n - 1, j + 2))
                j += 1
            hit_ranges.append((start, end))
            i = max(i + 1, j)
        else:
            i += 1

    if not hit_ranges:
        tail = [ln for ln in lines[-60:] if ln.strip()]
        return ["\n".join(tail)] if tail else ["(empty log)"]

    merged: List[Tuple[int, int]] = []
    for s, e in hit_ranges:
        if merged and s <= merged[-1][1] + 2:
            merged[-1] = (merged[-1][0], max(merged[-1][1], e))
        else:
            merged.append((s, e))

    blocks: List[str] = []
    total_lines = 0
    for s, e in merged:
        chunk = lines[s : e + 1]
        blocks.append("\n".join(chunk))
        total_lines += len(chunk)
        if total_lines >= 220:
            blocks.append("... (additional error context truncated; inspect job URL for full log)")
            break
    return blocks


def summarize_jobs(jobs: List[Dict[str, Any]]) -> str:
    parts = []
    for job in jobs:
        st = job.get("status", "?")
        conc = job.get("conclusion")
        label = conc if conc else st
        active_step = ""
        if st == "in_progress":
            for step in job.get("steps", []):
                if step.get("status") == "in_progress":
                    active_step = f" [{step.get('name')}]"
                    break
        parts.append(f"{job.get('name')}: {label}{active_step}")
    return " | ".join(parts) if parts else "waiting for jobs..."


def print_success_details(repo: str, token: str, run: Dict[str, Any]) -> None:
    run_id = run["id"]
    dur = format_duration(run.get("run_started_at") or run.get("created_at"), run.get("updated_at"))
    print(f"\n[SUCCESS] Run #{run_id} ({run.get('name')}) completed in {dur}")
    print(f"URL: {run.get('html_url')}")

    _, arts_data = gh_request(f"/repos/{repo}/actions/runs/{run_id}/artifacts", token)
    artifacts = arts_data.get("artifacts", [])
    if artifacts:
        print("Artifacts:")
        for art in artifacts:
            mb = art.get("size_in_bytes", 0) / (1024 * 1024)
            print(f"  - {art.get('name')} ({mb:.2f} MB) -> {art.get('archive_download_url')}")
    else:
        print("Artifacts: (none)")

    head_branch = run.get("head_branch")
    release_tags = []
    if head_branch and (head_branch.startswith("v") or head_branch.startswith("admin-v") or head_branch.startswith("connect-v")):
        release_tags.append(head_branch)
    if head_branch == "main":
        release_tags.append("connect-debug-latest")
    for tag in release_tags:
        try:
            _, rel = gh_request(f"/repos/{repo}/releases/tags/{urllib.parse.quote(tag, safe='')}", token)
            print(f"Release ({rel.get('tag_name')}): {rel.get('html_url')}")
            for asset in rel.get("assets", []):
                mb = asset.get("size", 0) / (1024 * 1024)
                print(f"  - Asset: {asset.get('name')} ({mb:.2f} MB) -> {asset.get('browser_download_url')}")
        except RuntimeError:
            pass


def print_failure_details(repo: str, token: str, run: Dict[str, Any]) -> None:
    run_id = run["id"]
    conclusion = run.get("conclusion") or run.get("status")
    dur = format_duration(run.get("run_started_at") or run.get("created_at"), run.get("updated_at"))
    print(f"\n[FAILED: {conclusion}] Run #{run_id} ({run.get('name')}) after {dur}")
    print(f"URL: {run.get('html_url')}")

    _, jobs_data = gh_request(f"/repos/{repo}/actions/runs/{run_id}/jobs?per_page=100", token)
    jobs = jobs_data.get("jobs", [])
    bad_jobs = [j for j in jobs if j.get("conclusion") in ("failure", "cancelled", "timed_out")]
    if not bad_jobs:
        bad_jobs = jobs

    for job in bad_jobs:
        failed_steps = [
            s.get("name")
            for s in job.get("steps", [])
            if s.get("conclusion") in ("failure", "cancelled", "timed_out")
        ]
        print(f"\n--- Job: {job.get('name')} ({job.get('conclusion') or job.get('status')}) ---")
        print(f"Job URL: {job.get('html_url')}")
        if failed_steps:
            print(f"Failed Step(s): {', '.join(failed_steps)}")

        try:
            _, log_bytes = gh_request(
                f"/repos/{repo}/actions/jobs/{job['id']}/logs",
                token,
                accept="application/vnd.github+json",
                as_bytes=True,
            )
            raw_log = log_bytes.decode("utf-8", errors="replace")
            blocks = extract_error_blocks(raw_log)
            print("Extracted Compiler / Build Error Summary:")
            for idx, blk in enumerate(blocks, 1):
                print(f"\n[Error Block {idx}]")
                print(blk)
        except Exception as exc:
            print(f"Could not download job log: {exc}")


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Watch GitHub Actions Android CI runs & extract compiler errors cleanly."
    )
    parser.add_argument("--repo", help="GitHub repo (owner/name). Auto-detected from origin if omitted.")
    parser.add_argument("--branch", help="Branch or tag name filter. Defaults to current git branch.")
    parser.add_argument("--sha", help="Exact commit SHA filter.")
    parser.add_argument("--run-id", type=int, help="Specific workflow run ID to inspect/watch.")
    parser.add_argument("--workflow", help="Workflow file or ID (e.g. android-ci-release.yml).")
    parser.add_argument(
        "--trigger",
        nargs="?",
        const="android-ci.yml",
        help="Trigger workflow_dispatch (default: android-ci.yml) before watching.",
    )
    parser.add_argument(
        "--input",
        action="append",
        default=[],
        metavar="KEY=VALUE",
        help="workflow_dispatch input (repeatable).",
    )
    parser.add_argument("--watch", action="store_true", help="Poll every --interval seconds until run finishes.")
    parser.add_argument("--interval", type=int, default=10, help="Polling interval in seconds (default: 10).")
    parser.add_argument("--wait-for-run", type=int, default=45, help="Seconds to wait for run registration (default: 45).")
    parser.add_argument("--logs-only", action="store_true", help="Immediately inspect & extract logs for the target run.")
    return parser.parse_args()


def main() -> int:
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    if hasattr(sys.stderr, "reconfigure"):
        sys.stderr.reconfigure(encoding="utf-8", errors="replace")
    args = parse_args()
    auto_repo, auto_branch, _ = detect_repo_and_git_meta()
    repo = args.repo or auto_repo
    if not repo:
        print("Error: Could not auto-detect GitHub repo from git remote. Pass --repo owner/name.", file=sys.stderr)
        return 2

    token = resolve_github_token()
    if not token:
        print("Error: No GitHub token found via env, `gh auth token`, or git credential store.", file=sys.stderr)
        return 2

    branch = args.branch
    if not branch and not args.sha and not args.run_id:
        branch = auto_branch if auto_branch and auto_branch != "HEAD" else None

    workflow = args.workflow or (args.trigger if args.trigger else None)
    run: Optional[Dict[str, Any]] = None

    if args.trigger:
        dispatch_ref = branch or "main"
        inputs: Dict[str, str] = {}
        for item in args.input:
            if "=" not in item:
                print(f"Invalid --input '{item}', expected KEY=VALUE.", file=sys.stderr)
                return 2
            k, v = item.split("=", 1)
            inputs[k.strip()] = v.strip()
        since = datetime.now(timezone.utc)
        trigger_workflow(repo, token, args.trigger, dispatch_ref, inputs)
        deadline = time.time() + args.wait_for_run
        while time.time() < deadline:
            time.sleep(3)
            run = find_latest_run(
                repo,
                token,
                branch=dispatch_ref,
                sha=None,
                workflow=workflow,
                event="workflow_dispatch",
                created_after=since.replace(microsecond=0) - timedelta(seconds=15),
            )
            if run:
                break
        if not run:
            run = find_latest_run(repo, token, branch=dispatch_ref, sha=None, workflow=workflow)

    elif args.run_id:
        _, run = gh_request(f"/repos/{repo}/actions/runs/{args.run_id}", token)

    else:
        deadline = time.time() + (args.wait_for_run if args.watch else 0)
        while True:
            run = find_latest_run(repo, token, branch=branch, sha=args.sha, workflow=workflow)
            if run or time.time() >= deadline:
                break
            time.sleep(3)

    if not run:
        print(f"No matching workflow run found for {repo} (branch={branch}, sha={args.sha}, workflow={workflow}).", file=sys.stderr)
        return 2

    run_id = run["id"]
    print(f"Watching {repo} | Run #{run_id} | {run.get('name')} | branch={run.get('head_branch')} | sha={str(run.get('head_sha', ''))[:7]}")
    print(f"URL: {run.get('html_url')}")

    if args.logs_only or not args.watch:
        status = run.get("status")
        conclusion = run.get("conclusion")
        print(f"Status: {status} | Conclusion: {conclusion}")
        if status != "completed":
            _, jobs_data = gh_request(f"/repos/{repo}/actions/runs/{run_id}/jobs?per_page=100", token)
            print("Jobs:", summarize_jobs(jobs_data.get("jobs", [])))
            return 0 if not args.logs_only else 1
        if conclusion == "success":
            print_success_details(repo, token, run)
            return 0
        print_failure_details(repo, token, run)
        return 1

    last_summary = ""
    while True:
        _, run = gh_request(f"/repos/{repo}/actions/runs/{run_id}", token)
        status = run.get("status")
        conclusion = run.get("conclusion")
        _, jobs_data = gh_request(f"/repos/{repo}/actions/runs/{run_id}/jobs?per_page=100", token)
        summary = summarize_jobs(jobs_data.get("jobs", []))
        elapsed = format_duration(run.get("run_started_at") or run.get("created_at"), run.get("updated_at") if status == "completed" else None)

        line = f"[{elapsed}] status={status} | {summary}"
        if line != last_summary:
            print(line, flush=True)
            last_summary = line

        if status == "completed":
            if conclusion == "success":
                print_success_details(repo, token, run)
                return 0
            print_failure_details(repo, token, run)
            return 1

        time.sleep(max(3, args.interval))


if __name__ == "__main__":
    sys.exit(main())
