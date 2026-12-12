import argparse
import csv
import hashlib
import html
import json
import mimetypes
import random
import re
import time
from dataclasses import asdict, dataclass
from pathlib import Path
from typing import Iterable
from urllib.parse import quote, urlencode, urljoin

import requests
from bs4 import BeautifulSoup


SCRIPT_DIR = Path(__file__).resolve().parent
REPO_ROOT = SCRIPT_DIR.parents[1]
DEFAULT_OUTPUT_DIR = SCRIPT_DIR / "output"
DEFAULT_IMAGE_DIR = REPO_ROOT / "yu-ai-agent-frontend" / "public" / "uploads" / "products" / "jd-anta-white-shoes"
DEFAULT_PUBLIC_PREFIX = "/uploads/products/jd-anta-white-shoes"
DEFAULT_AGGREGATION_URL = "https://www.jd.com/hprm/1318e733223bea2a810f.html"

WHITE_WORDS = ("白", "white", "象牙", "米白", "纸莎", "云朵", "珍珠", "乳白", "雪")
BRAND_WORDS = ("安踏", "anta")


@dataclass
class ProductRecord:
    product_code: str
    product_name: str
    product_type: str
    category_name: str
    spec_model: str
    unit: str
    brand: str
    color: str
    sale_price: str
    currency: str
    supplier_part_no: str
    source_url: str
    source_sku: str
    source_image_url: str
    local_image_path: str
    local_image_file: str


def make_session() -> requests.Session:
    session = requests.Session()
    session.headers.update(
        {
            "User-Agent": (
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
                "AppleWebKit/537.36 (KHTML, like Gecko) "
                "Chrome/124.0.0.0 Safari/537.36"
            ),
            "Accept-Language": "zh-CN,zh;q=0.9,en;q=0.8",
            "Accept": "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8",
            "Connection": "keep-alive",
        }
    )
    return session


def normalize_url(url: str) -> str:
    url = html.unescape((url or "").strip())
    if url.startswith("//"):
        return "https:" + url
    if url.startswith("http://"):
        return "https://" + url[len("http://") :]
    return url


def clean_text(value: str) -> str:
    text = BeautifulSoup(value or "", "lxml").get_text(" ", strip=True)
    return re.sub(r"\s+", " ", html.unescape(text)).strip()


def is_white_anta_shoe(name: str) -> bool:
    lowered = (name or "").lower()
    return any(word in lowered for word in BRAND_WORDS) and any(word in lowered for word in WHITE_WORDS)


def extract_sku(value: str) -> str | None:
    value = (value or "").strip()
    if re.fullmatch(r"\d{6,}", value):
        return value
    match = re.search(r"item\.jd\.com/(\d+)\.html", value)
    if match:
        return match.group(1)
    match = re.search(r"[?&]skuId=(\d+)", value)
    if match:
        return match.group(1)
    return None


def read_seed_skus(seed_file: Path | None) -> list[str]:
    if not seed_file or not seed_file.exists():
        return []
    skus: list[str] = []
    for raw in seed_file.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        sku = extract_sku(line)
        if sku and sku not in skus:
            skus.append(sku)
    return skus


def collect_from_desktop_search(session: requests.Session, keyword: str, page: int) -> list[dict]:
    params = {"keyword": keyword, "enc": "utf-8", "wq": keyword, "page": str(page * 2 - 1), "s": str((page - 1) * 60 + 1)}
    url = "https://search.jd.com/Search?" + urlencode(params)
    response = session.get(url, timeout=20, allow_redirects=False)
    if response.is_redirect:
        raise RuntimeError(f"JD search redirected to {response.headers.get('location')}")
    if response.status_code != 200:
        raise RuntimeError(f"JD search returned HTTP {response.status_code}")
    return parse_search_html(response.text)


def collect_from_ajax_search(session: requests.Session, keyword: str, page: int) -> list[dict]:
    params = {
        "keyword": keyword,
        "enc": "utf-8",
        "wq": keyword,
        "page": str(page * 2),
        "s": str((page - 1) * 60 + 31),
        "scrolling": "y",
        "tpl": "3_M",
        "log_id": f"{int(time.time())}.{random.randint(10000, 99999)}",
    }
    headers = {
        "Referer": "https://search.jd.com/Search?keyword=" + quote(keyword),
        "X-Requested-With": "XMLHttpRequest",
        "Accept": "text/html, */*; q=0.01",
    }
    response = session.get("https://search.jd.com/s_new.php", params=params, headers=headers, timeout=20)
    if response.status_code != 200:
        raise RuntimeError(f"JD ajax search returned HTTP {response.status_code}")
    text = response.text.strip()
    if text.startswith("{"):
        payload = response.json()
        body = payload.get("body", "")
        if isinstance(body, dict):
            raise RuntimeError(body.get("errorReason") or json.dumps(body, ensure_ascii=False))
        text = body
    return parse_search_html(text)


def collect_from_aggregation_page(session: requests.Session, base_url: str, page: int) -> list[dict]:
    if page <= 1:
        url = base_url
    else:
        separator = "&" if "?" in base_url else "?"
        url = base_url + separator + f"extAttrValue=expand_name,&electedExtAttrSet=&sort_type=sort_default&page={page}"
    response = session.get(url, timeout=20)
    if response.status_code != 200:
        raise RuntimeError(f"JD aggregation page returned HTTP {response.status_code}")
    soup = BeautifulSoup(response.text, "lxml")
    results: list[dict] = []
    for item in soup.select("li.sku-detail"):
        link = item.select_one("a.img-href[href]")
        image_node = item.select_one("a.img-href img") or item.select_one("img")
        if not link or not image_node:
            continue
        href = normalize_url(urljoin(url, link.get("href", "")))
        sku = extract_sku(href)
        name = clean_text(link.get("title") or image_node.get("alt") or link.get_text(" ", strip=True))
        image_url = normalize_url(image_node.get("data-lazy-img") or image_node.get("data-img") or image_node.get("src") or "")
        price_node = item.select_one(".jd-price") or item.select_one(".price") or item.select_one("[class*=price]")
        price = clean_text(price_node.get_text(" ", strip=True)) if price_node else ""
        if sku and name and image_url:
            results.append(
                {
                    "sku": sku,
                    "name": name,
                    "price": price,
                    "image_url": image_url,
                    "source_url": href,
                }
            )
    return results


def parse_search_html(markup: str) -> list[dict]:
    soup = BeautifulSoup(markup or "", "lxml")
    results: list[dict] = []
    for item in soup.select("li.gl-item"):
        sku = item.get("data-sku") or item.get("data-spu")
        if not sku:
            sku_tag = item.select_one("[data-sku]")
            sku = sku_tag.get("data-sku") if sku_tag else None
        name_node = item.select_one(".p-name em") or item.select_one(".p-name a")
        image_node = item.select_one(".p-img img")
        price_node = item.select_one(".p-price i")
        name = clean_text(str(name_node)) if name_node else ""
        image_url = ""
        if image_node:
            image_url = (
                image_node.get("data-lazy-img")
                or image_node.get("data-img")
                or image_node.get("src")
                or image_node.get("source-data-lazy-img")
                or ""
            )
        if sku and name and image_url:
            results.append(
                {
                    "sku": sku,
                    "name": name,
                    "price": clean_text(price_node.get_text(" ", strip=True)) if price_node else "",
                    "image_url": normalize_url(image_url),
                    "source_url": f"https://item.jd.com/{sku}.html",
                }
            )
    return results


def fetch_detail(session: requests.Session, sku: str) -> dict:
    url = f"https://item.jd.com/{sku}.html"
    response = session.get(url, headers={"Referer": "https://www.jd.com/"}, timeout=20, allow_redirects=False)
    if response.is_redirect or response.status_code != 200:
        return {"sku": sku, "source_url": url}
    text = response.text
    name = ""
    name_match = re.search(r'<div[^>]+class="sku-name"[^>]*>(.*?)</div>', text, re.S)
    if name_match:
        name = clean_text(name_match.group(1))
    image_url = ""
    og_match = re.search(r'<meta[^>]+property=["\']og:image["\'][^>]+content=["\']([^"\']+)["\']', text)
    if og_match:
        image_url = normalize_url(og_match.group(1))
    if not image_url:
        image_match = re.search(r"imageList\s*:\s*\[(.*?)\]", text, re.S)
        if image_match:
            first = re.search(r'["\']([^"\']+)["\']', image_match.group(1))
            if first:
                image_url = normalize_url("//img14.360buyimg.com/n1/" + first.group(1).lstrip("/"))
    return {"sku": sku, "name": name, "image_url": image_url, "source_url": url}


def collect_candidates(
    session: requests.Session,
    keywords: Iterable[str],
    seed_skus: list[str],
    limit: int,
    failures: list[dict],
    aggregation_url: str | None,
) -> list[dict]:
    seen: set[str] = set()
    candidates: list[dict] = []

    for sku in seed_skus:
        detail = fetch_detail(session, sku)
        if detail.get("name") or detail.get("image_url"):
            seen.add(sku)
            candidates.append(detail)

    if aggregation_url:
        page = 1
        while len(candidates) < limit and page <= 20:
            try:
                rows = collect_from_aggregation_page(session, aggregation_url, page)
            except Exception as exc:
                failures.append({"stage": "collect_from_aggregation_page", "keyword": aggregation_url, "page": page, "reason": str(exc)})
                rows = []
            if not rows:
                break
            for row in rows:
                sku = row.get("sku")
                if not sku or sku in seen:
                    continue
                if is_white_anta_shoe(row.get("name", "")):
                    seen.add(sku)
                    candidates.append(row)
                    if len(candidates) >= limit:
                        break
            page += 1
            time.sleep(random.uniform(0.5, 1.2))

    for keyword in keywords:
        page = 1
        while len(candidates) < limit and page <= 10:
            for collector in (collect_from_desktop_search, collect_from_ajax_search):
                try:
                    rows = collector(session, keyword, page)
                except Exception as exc:
                    failures.append({"stage": collector.__name__, "keyword": keyword, "page": page, "reason": str(exc)})
                    rows = []
                for row in rows:
                    sku = row.get("sku")
                    if not sku or sku in seen:
                        continue
                    if is_white_anta_shoe(row.get("name", "")):
                        seen.add(sku)
                        candidates.append(row)
                        if len(candidates) >= limit:
                            break
                if len(candidates) >= limit:
                    break
            page += 1
            time.sleep(random.uniform(0.8, 1.6))
    return candidates[:limit]


def guess_ext(content_type: str, url: str) -> str:
    ext = mimetypes.guess_extension((content_type or "").split(";")[0].strip()) or ""
    if ext in (".jpe", ".jpeg"):
        return ".jpg"
    if ext:
        return ext
    url_ext = Path(url.split("?", 1)[0]).suffix.lower()
    if url_ext in (".jpg", ".jpeg", ".png", ".webp"):
        return ".jpg" if url_ext == ".jpeg" else url_ext
    return ".jpg"


def download_image(session: requests.Session, image_url: str, image_dir: Path, code: str) -> tuple[str, str]:
    image_url = normalize_url(image_url)
    if not image_url:
        raise RuntimeError("missing image url")
    response = session.get(image_url, headers={"Referer": "https://item.jd.com/"}, timeout=30)
    if response.status_code != 200:
        raise RuntimeError(f"image HTTP {response.status_code}")
    content_type = response.headers.get("content-type", "")
    if "image" not in content_type and len(response.content) < 1024:
        raise RuntimeError(f"invalid image response: {content_type}")
    image_dir.mkdir(parents=True, exist_ok=True)
    ext = guess_ext(content_type, image_url)
    file_name = f"{code}{ext}"
    file_path = image_dir / file_name
    file_path.write_bytes(response.content)
    return file_name, f"{DEFAULT_PUBLIC_PREFIX}/{file_name}"


def build_records(session: requests.Session, candidates: list[dict], image_dir: Path, limit: int, failures: list[dict], no_download: bool) -> list[ProductRecord]:
    records: list[ProductRecord] = []
    for row in candidates:
        if len(records) >= limit:
            break
        code = f"KF-JD-ANTA-{len(records) + 1:04d}"
        sku = row.get("sku", "")
        name = clean_text(row.get("name", "")) or f"安踏白色鞋 SKU {sku}"
        image_url = normalize_url(row.get("image_url", ""))
        if not image_url and sku:
            detail = fetch_detail(session, sku)
            name = clean_text(detail.get("name") or name)
            image_url = normalize_url(detail.get("image_url") or image_url)
        local_file = ""
        local_path = ""
        if no_download:
            local_file = f"{code}.jpg"
            local_path = f"{DEFAULT_PUBLIC_PREFIX}/{local_file}"
        else:
            try:
                local_file, local_path = download_image(session, image_url, image_dir, code)
                time.sleep(random.uniform(0.4, 1.2))
            except Exception as exc:
                failures.append({"stage": "download_image", "keyword": sku, "page": "", "reason": str(exc)})
                continue
        records.append(
            ProductRecord(
                product_code=code,
                product_name=name,
                product_type="成品",
                category_name="鞋服 / 运动鞋",
                spec_model="京东安踏白色鞋款",
                unit="PCS",
                brand="安踏",
                color="白色",
                sale_price=str(row.get("price", "") or ""),
                currency="CNY",
                supplier_part_no=sku,
                source_url=row.get("source_url") or f"https://item.jd.com/{sku}.html",
                source_sku=sku,
                source_image_url=image_url,
                local_image_path=local_path,
                local_image_file=local_file,
            )
        )
    return records


def sql_quote(value: str | None) -> str:
    if value is None or value == "":
        return "null"
    return "'" + str(value).replace("\\", "\\\\").replace("'", "''") + "'"


def write_outputs(records: list[ProductRecord], failures: list[dict], output_dir: Path) -> None:
    output_dir.mkdir(parents=True, exist_ok=True)
    fields = list(ProductRecord.__dataclass_fields__.keys())
    with (output_dir / "products.csv").open("w", encoding="utf-8-sig", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=fields)
        writer.writeheader()
        for record in records:
            writer.writerow(asdict(record))
    (output_dir / "products.json").write_text(
        json.dumps([asdict(record) for record in records], ensure_ascii=False, indent=2),
        encoding="utf-8",
    )
    with (output_dir / "failures.csv").open("w", encoding="utf-8-sig", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=["stage", "keyword", "page", "reason"])
        writer.writeheader()
        for failure in failures:
            writer.writerow(failure)
    (output_dir / "import_products.sql").write_text(build_import_sql(records), encoding="utf-8")


def build_import_sql(records: list[ProductRecord]) -> str:
    task_no = "JD-ANTA-WHITE-" + hashlib.sha1(str(time.time()).encode()).hexdigest()[:10].upper()
    lines = [
        "set names utf8mb4;",
        "start transaction;",
        "insert into product_import_task (task_no, task_name, current_step, status, total_rows, valid_rows, new_count, imported_count, created_by)",
        f"values ({sql_quote(task_no)}, '京东安踏白色鞋主图采集导入', 'import', 'imported', {len(records)}, {len(records)}, {len(records)}, {len(records)}, 0);",
        "set @task_id = last_insert_id();",
    ]
    for record in records:
        price = record.sale_price if re.fullmatch(r"\d+(\.\d+)?", record.sale_price or "") else None
        lines.extend(
            [
                "insert into product (product_code, product_name, product_type, category_name, spec_model, unit, color, brand, supplier_part_no, sale_price, currency, status, source_task_id, created_by, updated_by, deleted)",
                "values ("
                + ", ".join(
                    [
                        sql_quote(record.product_code),
                        sql_quote(record.product_name),
                        sql_quote(record.product_type),
                        sql_quote(record.category_name),
                        sql_quote(record.spec_model),
                        sql_quote(record.unit),
                        sql_quote(record.color),
                        sql_quote(record.brand),
                        sql_quote(record.supplier_part_no),
                        price or "null",
                        sql_quote(record.currency),
                        "'active'",
                        "@task_id",
                        "0",
                        "0",
                        "0",
                    ]
                )
                + ")",
                "on duplicate key update product_name = values(product_name), category_name = values(category_name), spec_model = values(spec_model), "
                "unit = values(unit), color = values(color), brand = values(brand), supplier_part_no = values(supplier_part_no), "
                "sale_price = values(sale_price), source_task_id = values(source_task_id), deleted = 0;",
                f"set @product_id = (select id from product where product_code = {sql_quote(record.product_code)} limit 1);",
                "insert into product_attachment (product_id, task_id, attachment_type, original_name, storage_path, mime_type, file_size, source, deleted)",
                f"select @product_id, @task_id, 'main_image', {sql_quote(record.local_image_file)}, {sql_quote(record.local_image_path)}, 'image/jpeg', null, 'jd_crawler', 0",
                "where not exists (select 1 from product_attachment where product_id = @product_id and attachment_type = 'main_image' and storage_path = "
                + sql_quote(record.local_image_path)
                + " and deleted = 0);",
                "insert into product_import_audit_log (task_id, product_id, action, after_json, operator_id, operator_name)",
                f"values (@task_id, @product_id, 'jd_crawler_import', json_object('sourceUrl', {sql_quote(record.source_url)}, 'imagePath', {sql_quote(record.local_image_path)}), 0, '系统');",
            ]
        )
    lines.append("commit;")
    return "\n".join(lines) + "\n"


def main() -> int:
    parser = argparse.ArgumentParser(description="Collect JD Anta white shoes and create ERP product import files.")
    parser.add_argument("--limit", type=int, default=100)
    parser.add_argument("--keyword", action="append", help="Search keyword. Can be passed multiple times.")
    parser.add_argument("--seed-file", type=Path, default=SCRIPT_DIR / "seed_urls.example.txt")
    parser.add_argument("--aggregation-url", default=DEFAULT_AGGREGATION_URL)
    parser.add_argument("--output-dir", type=Path, default=DEFAULT_OUTPUT_DIR)
    parser.add_argument("--image-dir", type=Path, default=DEFAULT_IMAGE_DIR)
    parser.add_argument("--no-download", action="store_true", help="Generate CSV/SQL without downloading images.")
    args = parser.parse_args()

    keywords = args.keyword or [
        "安踏 白色 鞋",
        "安踏 小白鞋",
        "安踏 白色 跑步鞋",
        "安踏 白色 板鞋",
        "ANTA white shoes",
    ]
    session = make_session()
    failures: list[dict] = []
    seed_skus = read_seed_skus(args.seed_file)
    candidates = collect_candidates(session, keywords, seed_skus, args.limit, failures, args.aggregation_url)
    records = build_records(session, candidates, args.image_dir, args.limit, failures, args.no_download)
    write_outputs(records, failures, args.output_dir)
    print(f"Collected records: {len(records)}")
    print(f"Output dir: {args.output_dir}")
    print(f"Image dir: {args.image_dir}")
    if failures:
        print(f"Failures: {len(failures)}; see {args.output_dir / 'failures.csv'}")
    return 0 if records else 2


if __name__ == "__main__":
    raise SystemExit(main())
