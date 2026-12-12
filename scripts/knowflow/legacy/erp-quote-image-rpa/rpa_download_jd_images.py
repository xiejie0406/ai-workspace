#!/usr/bin/env python3
"""
Conservative production RPA for JD image collection.

Features:
- 1 main image + up to 4 extra images per item (max 5)
- resume mode (skip completed tasks)
- batch pause + random delays
- stop on captcha / high consecutive failures
- progress checkpoint
- explicit tracking outputs:
  - completed sheet
  - retry queue sheet
"""

from __future__ import annotations

import argparse
import mimetypes
import random
import re
import shutil
import time
from dataclasses import dataclass
from pathlib import Path
from typing import Any
from urllib.parse import urlparse

import pandas as pd
import requests
from PIL import Image
from playwright.sync_api import TimeoutError as PlaywrightTimeoutError
from playwright.sync_api import sync_playwright


SCRIPT_DIR = Path(__file__).resolve().parent
DEFAULT_INPUT = SCRIPT_DIR / "output" / "rpa_source_links.xlsx"
DEFAULT_IMAGE_DIR = SCRIPT_DIR / "output" / "images"
DEFAULT_RESULT = SCRIPT_DIR / "output" / "rpa_download_result.xlsx"
DEFAULT_USER_DATA_DIR = SCRIPT_DIR / "output" / "browser_profile"
MAX_IMAGES = 5
DONE_STATUSES = {"success", "partial_success", "reused_success", "reused_partial_success"}


class CaptchaDetected(Exception):
    pass


@dataclass
class RuntimeStats:
    started_at: float
    processed: int = 0
    success: int = 0
    partial: int = 0
    failed: int = 0
    skipped: int = 0

    @property
    def elapsed_seconds(self) -> float:
        return max(time.time() - self.started_at, 0.001)

    @property
    def throughput_per_min(self) -> float:
        return (self.processed / self.elapsed_seconds) * 60.0


def clean_text(value: object) -> str:
    if value is None:
        return ""
    text = str(value).strip()
    if text.lower() == "nan":
        return ""
    return text


def normalize_url(url: str) -> str:
    url = clean_text(url)
    if url.startswith("//"):
        return "https:" + url
    if url.startswith("http://"):
        return "https://" + url[len("http://") :]
    if url.startswith("/"):
        return "https://item.jd.com" + url
    if url.startswith("https://"):
        prefix = "https://"
        body = re.sub(r"/{2,}", "/", url[len(prefix) :])
        return prefix + body
    return url


def safe_name(name: str) -> str:
    return re.sub(r'[\\/:*?"<>|]+', "_", clean_text(name)).strip(" ._")


def detect_column(df: pd.DataFrame, aliases: list[str]) -> str | None:
    normalized = {"".join(str(c).lower().split()): c for c in df.columns}
    for alias in aliases:
        key = "".join(alias.lower().split())
        if key in normalized:
            return normalized[key]
    return None


def url_key(url: str) -> str:
    url = normalize_url(url)
    base = url.split("?", 1)[0].strip().lower()
    file_name = Path(urlparse(base).path).name.lower()
    return file_name or base


def task_key(seq: str, item_no: str, serial_no: str, source_link: str) -> str:
    return "|".join(
        [
            clean_text(seq),
            clean_text(item_no).lower(),
            clean_text(serial_no).lower(),
            normalize_url(source_link).lower(),
        ]
    )


def looks_like_product_image(url: str) -> bool:
    u = normalize_url(url)
    if not u:
        return False
    lower = u.lower()
    host = (urlparse(lower).hostname or "").lower()
    if "360buyimg.com" not in host:
        return False
    if "jfs/" not in lower:
        return False
    if any(x in lower for x in ["captcha", "jcm.jd.com", "/pre", ".svg"]):
        return False
    return True


def upgrade_jd_image_url(url: str) -> str:
    url = normalize_url(url)
    if not url:
        return ""
    return re.sub(r"/n\d+/", "/n1/", url)


def extract_image_list_from_html(markup: str) -> list[str]:
    if not markup:
        return []
    urls: list[str] = []

    for m in re.finditer(r"imageList\s*[:=]\s*\[(.*?)\]", markup, re.S):
        block = m.group(1)
        for q in re.findall(r'["\']([^"\']+)["\']', block):
            v = q.strip()
            if not v:
                continue
            if v.startswith("jfs/"):
                v = "//img10.360buyimg.com/n1/" + v
            urls.append(v)

    for q in re.findall(r'"(?:mainImg|masterImg|defaultImg)"\s*:\s*"([^"]+)"', markup):
        urls.append(q)

    for q in re.findall(r'https?://[^"\']*360buyimg\.com/[^"\']+', markup):
        urls.append(q)
    for q in re.findall(r'//[^"\']*360buyimg\.com/[^"\']+', markup):
        urls.append("https:" + q.lstrip("/"))

    return urls


def extract_image_candidates(page, limit: int = MAX_IMAGES) -> list[str]:
    seed_urls: list[str] = []

    for selector, attr in [
        ("meta[property='og:image']", "content"),
        ("img#spec-img", "src"),
        ("img#spec-img", "data-origin"),
        ("div.jqzoom img", "src"),
    ]:
        node = page.query_selector(selector)
        if not node:
            continue
        value = upgrade_jd_image_url(node.get_attribute(attr) or "")
        if value:
            seed_urls.append(value)

    for raw in extract_image_list_from_html(page.content()):
        value = upgrade_jd_image_url(raw)
        if value:
            seed_urls.append(value)

    thumbs = page.evaluate(
        """() => {
          const vals = [];
          for (const img of Array.from(document.querySelectorAll('.spec-list img, #spec-list img, .lh img'))) {
            const src = img.getAttribute('data-url')
              || img.getAttribute('data-origin')
              || img.getAttribute('data-lazy-img')
              || img.getAttribute('src')
              || '';
            if (src) vals.push(src);
          }
          return vals;
        }"""
    )
    for raw in thumbs or []:
        value = upgrade_jd_image_url(raw)
        if value:
            seed_urls.append(value)

    fallback = page.evaluate(
        """() => {
          const arr = [];
          for (const img of Array.from(document.querySelectorAll('img'))) {
            const src = img.getAttribute('src')
              || img.getAttribute('data-lazy-img')
              || img.getAttribute('data-origin')
              || '';
            if (!src) continue;
            const width = Number(img.naturalWidth || img.width || 0);
            const height = Number(img.naturalHeight || img.height || 0);
            const score = (width * height) + (src.includes('360buyimg') ? 1000000 : 0);
            arr.push({ src, score });
          }
          arr.sort((a, b) => b.score - a.score);
          return arr.map(x => x.src);
        }"""
    )
    for raw in fallback or []:
        value = upgrade_jd_image_url(raw)
        if value:
            seed_urls.append(value)

    dedup: list[str] = []
    seen: set[str] = set()
    for url in seed_urls:
        if not looks_like_product_image(url):
            continue
        key = url_key(url)
        if not key or key in seen:
            continue
        seen.add(key)
        dedup.append(url)
        if len(dedup) >= limit:
            break
    return dedup


def guess_ext(content_type: str, image_url: str) -> str:
    ext = mimetypes.guess_extension((content_type or "").split(";")[0].strip())
    if ext:
        return ".jpg" if ext == ".jpe" else ext
    path = urlparse(image_url).path or ""
    m = re.search(r"\.(jpg|jpeg|png|webp|gif|bmp)$", path, re.I)
    return "." + m.group(1).lower() if m else ".jpg"


def remove_existing_images(image_dir: Path, base_name: str) -> None:
    for p in image_dir.glob(f"{base_name}*"):
        if p.is_file():
            p.unlink(missing_ok=True)


def download_image(
    session: requests.Session,
    image_url: str,
    referer: str,
    target_without_ext: Path,
    min_side: int,
) -> tuple[str, int]:
    headers = {"Referer": referer or "https://item.jd.com/"}
    response = session.get(image_url, headers=headers, timeout=35)
    response.raise_for_status()
    content_type = response.headers.get("Content-Type", "")
    if "image" not in content_type.lower() and len(response.content) < 1024:
        raise RuntimeError(f"downloaded payload is not image: {content_type}")

    ext = guess_ext(content_type, image_url)
    final_path = target_without_ext.with_suffix(ext)
    if final_path.exists():
        final_path = final_path.with_name(f"{final_path.stem}_{int(time.time())}{ext}")
    final_path.write_bytes(response.content)

    try:
        with Image.open(final_path) as im:
            w, h = im.size
            if min(w, h) < min_side:
                final_path.unlink(missing_ok=True)
                raise RuntimeError(f"image too small: {w}x{h}")
    except RuntimeError:
        raise
    except Exception:
        final_path.unlink(missing_ok=True)
        raise RuntimeError("downloaded file is not a valid image")

    return str(final_path), len(response.content)


def init_output_row(seq: str, item_no: str, serial_no: str, source_link: str) -> dict[str, Any]:
    return {
        "seq": seq,
        "item_no": item_no,
        "serial_no": serial_no,
        "source_link": source_link,
        "main_image_url": "",
        "main_image_path": "",
        "extra1_url": "",
        "extra1_path": "",
        "extra2_url": "",
        "extra2_path": "",
        "extra3_url": "",
        "extra3_path": "",
        "extra4_url": "",
        "extra4_path": "",
        "image_count": 0,
        "total_bytes": 0,
        "status": "",
        "error": "",
        "task_key": task_key(seq, item_no, serial_no, source_link),
        "need_retry": 0,
        "attempt_count": 0,
        "last_attempt_at": "",
    }


def make_base_name(i: int, item_no: str, serial_no: str) -> str:
    return safe_name(f"{serial_no}_{item_no}") or safe_name(serial_no) or safe_name(item_no) or f"item_{i}"


def fill_image_fields(out: dict[str, Any], urls: list[str], paths: list[str], bytes_sum: int) -> None:
    out["image_count"] = len(urls)
    out["total_bytes"] = bytes_sum
    if urls:
        out["main_image_url"] = urls[0]
    if paths:
        out["main_image_path"] = paths[0]

    slots = ["extra1", "extra2", "extra3", "extra4"]
    for idx, slot in enumerate(slots, start=1):
        if idx < len(urls):
            out[f"{slot}_url"] = urls[idx]
        if idx < len(paths):
            out[f"{slot}_path"] = paths[idx]


def clone_images_for_reuse(
    image_dir: Path,
    base_name: str,
    cached_paths: list[str],
    keep_history: bool,
) -> list[str]:
    if not keep_history:
        remove_existing_images(image_dir, base_name)
    new_paths: list[str] = []
    for idx, src in enumerate(cached_paths, start=1):
        src_path = Path(src)
        if not src_path.exists():
            continue
        slot = "main" if idx == 1 else f"extra{idx - 1}"
        dst = image_dir / f"{base_name}_{idx:02d}_{slot}{src_path.suffix.lower() or '.jpg'}"
        if dst.exists():
            dst = dst.with_name(f"{dst.stem}_{int(time.time())}{dst.suffix}")
        shutil.copy2(src_path, dst)
        new_paths.append(str(dst))
    return new_paths


def save_result_files(result_df: pd.DataFrame, target_xlsx: Path) -> tuple[Path, Path]:
    csv_target = target_xlsx.with_suffix(".csv")
    try:
        result_df.to_excel(target_xlsx, index=False)
        result_df.to_csv(csv_target, index=False, encoding="utf-8-sig")
        return target_xlsx, csv_target
    except PermissionError:
        ts = time.strftime("%Y%m%d_%H%M%S")
        fallback_xlsx = target_xlsx.with_name(f"{target_xlsx.stem}_{ts}.xlsx")
        fallback_csv = fallback_xlsx.with_suffix(".csv")
        result_df.to_excel(fallback_xlsx, index=False)
        result_df.to_csv(fallback_csv, index=False, encoding="utf-8-sig")
        return fallback_xlsx, fallback_csv


def write_progress_csv(rows: list[dict[str, Any]], result_xlsx: Path) -> Path:
    progress_path = result_xlsx.with_suffix(".progress.csv")
    pd.DataFrame(rows).to_csv(progress_path, index=False, encoding="utf-8-sig")
    return progress_path


def export_tracking_views(result_df: pd.DataFrame, result_xlsx: Path) -> tuple[Path, Path]:
    completed = result_df[result_df["status"].isin(["success", "partial_success"])].copy()
    retry_queue = result_df[result_df["need_retry"] == 1].copy()

    completed_xlsx = result_xlsx.with_name(f"{result_xlsx.stem}_completed.xlsx")
    retry_xlsx = result_xlsx.with_name(f"{result_xlsx.stem}_retry_queue.xlsx")
    completed.to_excel(completed_xlsx, index=False)
    retry_queue.to_excel(retry_xlsx, index=False)
    return completed_xlsx, retry_xlsx


def build_done_key_set_from_result(result_path: Path) -> set[str]:
    if not result_path.exists():
        return set()
    try:
        df = pd.read_excel(result_path, dtype=str).fillna("")
    except Exception:
        return set()

    key_col = "task_key" if "task_key" in df.columns else None
    status_col = "status" if "status" in df.columns else None
    if not key_col or not status_col:
        return set()
    done_df = df[df[status_col].isin(list(DONE_STATUSES))]
    return set(done_df[key_col].map(clean_text).tolist())


def maybe_sleep(min_s: float, max_s: float) -> None:
    if max_s <= 0:
        return
    min_v = max(min_s, 0.0)
    max_v = max(max_s, min_v)
    time.sleep(random.uniform(min_v, max_v))


def is_risk_page(page) -> bool:
    u = (page.url or "").lower()
    t = (page.title() or "").lower()
    return (
        "risk_handler" in u
        or "captcha" in u
        or "verify" in u
        or "验证" in t
    )


def wait_for_manual_verification(page, timeout_seconds: int) -> bool:
    deadline = time.time() + max(timeout_seconds, 0)
    while time.time() < deadline:
        if not is_risk_page(page):
            return True
        time.sleep(1.0)
    return False


def main() -> None:
    parser = argparse.ArgumentParser(description="Conservative RPA image collection.")
    parser.add_argument("--input", type=Path, default=DEFAULT_INPUT, help="input task xlsx")
    parser.add_argument("--image-dir", type=Path, default=DEFAULT_IMAGE_DIR, help="image output directory")
    parser.add_argument("--result", type=Path, default=DEFAULT_RESULT, help="result xlsx path")
    parser.add_argument("--start-row", type=int, default=1, help="start row in input (1-based)")
    parser.add_argument("--max-count", type=int, default=0, help="max rows to process, 0 = all")
    parser.add_argument("--headed", action="store_true", help="run browser in headed mode")
    parser.add_argument("--user-data-dir", type=Path, default=DEFAULT_USER_DATA_DIR, help="persistent browser profile directory")
    parser.add_argument("--min-side", type=int, default=220, help="minimum image side in pixels")
    parser.add_argument("--keep-history", action="store_true", help="keep old images")
    parser.add_argument("--reuse-by-link", dest="reuse_by_link", action="store_true", default=True, help="reuse successful result for duplicate source_link")
    parser.add_argument("--no-reuse-by-link", dest="reuse_by_link", action="store_false", help="disable duplicate-link reuse")

    parser.add_argument("--skip-completed", action="store_true", default=True, help="skip done tasks by task_key")
    parser.add_argument("--retry-per-item", type=int, default=1, help="retries per row")
    parser.add_argument("--stop-on-captcha", action="store_true", default=True, help="stop all on captcha")
    parser.add_argument("--max-consecutive-failures", type=int, default=8, help="stop when threshold reached")
    parser.add_argument("--batch-size", type=int, default=30, help="batch size before pause")
    parser.add_argument("--batch-pause-min", type=float, default=120.0, help="min batch pause seconds")
    parser.add_argument("--batch-pause-max", type=float, default=240.0, help="max batch pause seconds")
    parser.add_argument("--page-settle-min", type=float, default=1.0, help="min settle seconds")
    parser.add_argument("--page-settle-max", type=float, default=2.2, help="max settle seconds")
    parser.add_argument("--download-gap-min", type=float, default=0.2, help="min download gap seconds")
    parser.add_argument("--download-gap-max", type=float, default=0.7, help="max download gap seconds")
    parser.add_argument("--item-gap-min", type=float, default=2.0, help="min item gap seconds")
    parser.add_argument("--item-gap-max", type=float, default=5.0, help="max item gap seconds")
    parser.add_argument("--checkpoint-every", type=int, default=20, help="write progress every N processed rows")
    parser.add_argument("--captcha-wait-seconds", type=int, default=180, help="when risk page appears, wait for manual verification in headed mode")

    args = parser.parse_args()

    if not args.input.exists():
        raise SystemExit(f"input file not found: {args.input}")

    df = pd.read_excel(args.input, dtype=str).fillna("")
    item_col = detect_column(df, ["货号", "品号", "sku", "item_no"])
    serial_col = detect_column(df, ["编号", "商品编码", "编码", "serial_no"])
    link_col = detect_column(df, ["本店参考链接", "参考链接", "商品链接", "京东链接", "链接", "source_link"])
    seq_col = detect_column(df, ["序号", "seq"])
    for name, col in [("item", item_col), ("serial", serial_col), ("link", link_col)]:
        if not col:
            raise SystemExit(f"missing required column for {name}. got columns: {list(df.columns)}")

    start_index = max(args.start_row - 1, 0)
    work_df = df.iloc[start_index:].copy()
    if args.max_count > 0:
        work_df = work_df.head(args.max_count)

    args.image_dir.mkdir(parents=True, exist_ok=True)
    args.result.parent.mkdir(parents=True, exist_ok=True)

    done_keys = build_done_key_set_from_result(args.result) if args.skip_completed else set()
    stats = RuntimeStats(started_at=time.time())
    rows: list[dict[str, Any]] = []
    consecutive_failures = 0
    stop_reason = ""
    total = len(work_df)

    print(f"rows to scan: {total}")
    print(f"done keys loaded: {len(done_keys)}")

    session = requests.Session()
    session.headers.update(
        {
            "User-Agent": (
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
                "AppleWebKit/537.36 (KHTML, like Gecko) "
                "Chrome/124.0.0.0 Safari/537.36"
            ),
            "Accept-Language": "zh-CN,zh;q=0.9,en;q=0.8",
        }
    )

    with sync_playwright() as p:
        context = p.chromium.launch_persistent_context(
            str(args.user_data_dir),
            headless=not args.headed,
            locale="zh-CN",
            user_agent=session.headers["User-Agent"],
            viewport={"width": 1366, "height": 900},
        )

        for i, (_, row) in enumerate(work_df.iterrows(), start=1):
            item_no = clean_text(row.get(item_col))
            serial_no = clean_text(row.get(serial_col))
            source_link = normalize_url(row.get(link_col))
            seq = clean_text(row.get(seq_col)) if seq_col else str(start_index + i)
            if not seq:
                seq = str(start_index + i)

            out = init_output_row(seq, item_no, serial_no, source_link)
            key = out["task_key"]

            if args.skip_completed and key in done_keys:
                out["status"] = "skipped_completed"
                out["need_retry"] = 0
                out["last_attempt_at"] = time.strftime("%Y-%m-%d %H:%M:%S")
                rows.append(out)
                stats.processed += 1
                stats.skipped += 1
                print(f"[{i}/{total}] skip completed: {serial_no}_{item_no}")
                continue

            print(f"[{i}/{total}] processing: {serial_no}_{item_no}")
            out["attempt_count"] = 0

            if not source_link:
                out["status"] = "failed"
                out["error"] = "missing source_link"
                out["need_retry"] = 1
                out["last_attempt_at"] = time.strftime("%Y-%m-%d %H:%M:%S")
                rows.append(out)
                stats.processed += 1
                stats.failed += 1
                consecutive_failures += 1
                continue

            page = context.new_page()
            row_done = False
            last_error = ""

            try:
                for attempt in range(1, args.retry_per_item + 2):
                    out["attempt_count"] = attempt
                    try:
                        page.goto(source_link, wait_until="domcontentloaded", timeout=45000)
                        maybe_sleep(args.page_settle_min, args.page_settle_max)

                        final_url = page.url or ""
                        if is_risk_page(page):
                            if args.headed and args.captcha_wait_seconds > 0:
                                print(f"risk page detected, please verify manually within {args.captcha_wait_seconds}s ...")
                                solved = wait_for_manual_verification(page, args.captcha_wait_seconds)
                                if solved:
                                    page.goto(source_link, wait_until="domcontentloaded", timeout=45000)
                                    maybe_sleep(args.page_settle_min, args.page_settle_max)
                                    final_url = page.url or ""
                                else:
                                    raise CaptchaDetected(f"captcha timeout: {final_url}")
                            else:
                                raise CaptchaDetected(f"captcha detected: {final_url}")

                        image_urls = extract_image_candidates(page, limit=MAX_IMAGES)
                        if not image_urls:
                            raise RuntimeError("no image urls extracted")

                        base_name = safe_name(f"{serial_no}_{item_no}") or safe_name(serial_no) or safe_name(item_no) or f"item_{i}"
                        if not args.keep_history:
                            remove_existing_images(args.image_dir, base_name)

                        local_paths: list[str] = []
                        bytes_sum = 0
                        for idx, img_url in enumerate(image_urls, start=1):
                            slot = "main" if idx == 1 else f"extra{idx - 1}"
                            target = args.image_dir / f"{base_name}_{idx:02d}_{slot}"
                            local_path, byte_size = download_image(session, img_url, final_url or source_link, target, args.min_side)
                            local_paths.append(local_path)
                            bytes_sum += byte_size
                            maybe_sleep(args.download_gap_min, args.download_gap_max)

                        fill_image_fields(out, image_urls, local_paths, bytes_sum)
                        out["status"] = "success" if len(local_paths) >= MAX_IMAGES else "partial_success"
                        out["need_retry"] = 0 if out["status"] in DONE_STATUSES else 1
                        if out["status"] == "partial_success":
                            out["error"] = f"only {len(local_paths)} images available"
                        out["last_attempt_at"] = time.strftime("%Y-%m-%d %H:%M:%S")
                        row_done = True
                        break
                    except CaptchaDetected:
                        raise
                    except Exception as ex:
                        last_error = str(ex)
                        if attempt > args.retry_per_item:
                            break
                        maybe_sleep(2.0, 5.0)

                if not row_done:
                    out["status"] = "failed"
                    out["error"] = last_error or "unknown failure"
                    out["need_retry"] = 1
                    out["last_attempt_at"] = time.strftime("%Y-%m-%d %H:%M:%S")

            except CaptchaDetected as ex:
                out["status"] = "failed"
                out["error"] = str(ex)
                out["need_retry"] = 1
                out["last_attempt_at"] = time.strftime("%Y-%m-%d %H:%M:%S")
                rows.append(out)
                stats.processed += 1
                stats.failed += 1
                stop_reason = "captcha detected"
                if args.stop_on_captcha:
                    print("stop: captcha detected.")
                    break
            except PlaywrightTimeoutError:
                out["status"] = "failed"
                out["error"] = "page timeout"
                out["need_retry"] = 1
                out["last_attempt_at"] = time.strftime("%Y-%m-%d %H:%M:%S")
                rows.append(out)
                stats.processed += 1
                stats.failed += 1
            finally:
                page.close()

            if out not in rows:
                rows.append(out)
                stats.processed += 1
                if out["status"] == "success":
                    stats.success += 1
                    consecutive_failures = 0
                elif out["status"] == "partial_success":
                    stats.partial += 1
                    consecutive_failures = 0
                elif out["status"] == "skipped_completed":
                    stats.skipped += 1
                    consecutive_failures = 0
                else:
                    stats.failed += 1
                    consecutive_failures += 1

            if args.checkpoint_every > 0 and stats.processed % args.checkpoint_every == 0:
                progress = write_progress_csv(rows, args.result)
                print(f"checkpoint: {progress}")

            if consecutive_failures >= args.max_consecutive_failures:
                stop_reason = f"consecutive failures reached {args.max_consecutive_failures}"
                print(f"stop: {stop_reason}")
                break

            if stats.processed % args.batch_size == 0:
                print(f"batch pause after {stats.processed} rows")
                maybe_sleep(args.batch_pause_min, args.batch_pause_max)
            else:
                maybe_sleep(args.item_gap_min, args.item_gap_max)

        context.close()

    result_df = pd.DataFrame(rows)
    actual_xlsx, actual_csv = save_result_files(result_df, args.result)
    progress_csv = write_progress_csv(rows, args.result)
    completed_xlsx, retry_xlsx = export_tracking_views(result_df, args.result)

    print("\n=== Run Summary ===")
    print(f"processed: {stats.processed}")
    print(f"success: {stats.success}")
    print(f"partial: {stats.partial}")
    print(f"failed: {stats.failed}")
    print(f"skipped: {stats.skipped}")
    print(f"elapsed: {stats.elapsed_seconds:.1f}s")
    print(f"throughput: {stats.throughput_per_min:.2f} rows/min")
    if stop_reason:
        print(f"stop_reason: {stop_reason}")
    print(f"result_xlsx: {actual_xlsx}")
    print(f"result_csv: {actual_csv}")
    print(f"progress_csv: {progress_csv}")
    print(f"completed_xlsx: {completed_xlsx}")
    print(f"retry_queue_xlsx: {retry_xlsx}")


if __name__ == "__main__":
    main()
