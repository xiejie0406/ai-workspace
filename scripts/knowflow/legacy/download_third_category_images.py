import argparse
import json
import os
import re
import sys
import time
from pathlib import Path
from urllib.parse import urlparse

import requests
from bs4 import BeautifulSoup
import win32com.client


USER_AGENT = (
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
)


def clean_text(value) -> str:
    if value is None:
        return ""
    text = str(value).replace("\xa0", " ").strip()
    if text.lower() == "none":
        return ""
    return text


def safe_name(text: str) -> str:
    text = re.sub(r"[\\\\/:*?\"<>|]+", "_", text)
    text = re.sub(r"\s+", " ", text).strip()
    return text[:80] if text else "unknown"


def pick_ext_from_url(url: str) -> str:
    path = urlparse(url).path.lower()
    if path.endswith(".png"):
        return ".png"
    if path.endswith(".webp"):
        return ".webp"
    if path.endswith(".jpeg"):
        return ".jpeg"
    return ".jpg"


def read_unique_category_products(xls_path: Path, category_col="三级分类", product_col="商品名称"):
    excel = win32com.client.DispatchEx("Excel.Application")
    excel.Visible = False
    excel.DisplayAlerts = False
    wb = None
    result = []
    try:
        wb = excel.Workbooks.Open(str(xls_path))
        ws = wb.Worksheets(1)
        used = ws.UsedRange
        rows = used.Rows.Count
        cols = used.Columns.Count

        headers = {}
        for c in range(1, cols + 1):
            name = clean_text(ws.Cells(1, c).Value)
            if name:
                headers[name] = c

        if category_col not in headers or product_col not in headers:
            raise ValueError(
                f"找不到列：{category_col} / {product_col}，实际表头有：{list(headers.keys())}"
            )

        seen = set()
        category_idx = headers[category_col]
        product_idx = headers[product_col]

        for r in range(2, rows + 1):
            category = clean_text(ws.Cells(r, category_idx).Value)
            product = clean_text(ws.Cells(r, product_idx).Value)
            if not category or not product:
                continue
            if category in seen:
                continue
            seen.add(category)
            result.append((category, product))
    finally:
        if wb is not None:
            wb.Close(False)
        excel.Quit()
    return result


def search_bing_image_urls(query: str, max_count: int = 20):
    url = "https://www.bing.com/images/search"
    params = {"q": query, "form": "HDRSC2"}
    headers = {"User-Agent": USER_AGENT}
    resp = requests.get(url, params=params, headers=headers, timeout=20)
    resp.raise_for_status()

    soup = BeautifulSoup(resp.text, "html.parser")
    urls = []
    for a in soup.select("a.iusc"):
        m = a.get("m")
        if not m:
            continue
        try:
            data = json.loads(m)
        except json.JSONDecodeError:
            continue
        img_url = data.get("murl")
        if not img_url or not img_url.startswith("http"):
            continue
        if img_url in urls:
            continue
        urls.append(img_url)
        if len(urls) >= max_count:
            break
    return urls


def download_images(image_urls, save_dir: Path, prefix: str, need_count: int = 3):
    save_dir.mkdir(parents=True, exist_ok=True)
    downloaded = []
    for url in image_urls:
        i = len(downloaded) + 1
        try:
            resp = requests.get(url, headers={"User-Agent": USER_AGENT}, timeout=20)
            resp.raise_for_status()
            ext = pick_ext_from_url(url)
            file_path = save_dir / f"{prefix}_{i}{ext}"
            file_path.write_bytes(resp.content)
            downloaded.append(file_path)
            print(f"  下载成功: {file_path}")
            if len(downloaded) >= need_count:
                break
        except Exception as e:
            print(f"  下载失败: {url} -> {e}")
    return downloaded


def main():
    # Windows 控制台常见 GBK 编码场景，避免日志输出因特殊字符中断任务
    try:
        sys.stdout.reconfigure(errors="ignore")
    except Exception:
        pass

    parser = argparse.ArgumentParser(description="按三级分类去重后，每类商品下载 3 张图片")
    parser.add_argument(
        "--xls",
        default=r"C:\Users\admin\Desktop\ai报价\ExportBill_20260424011545.xls",
        help="Excel xls 文件路径",
    )
    parser.add_argument(
        "--output",
        default=r"C:\Users\admin\Desktop\ai报价\三级分类商品图",
        help="图片输出目录",
    )
    parser.add_argument("--max-categories", type=int, default=0, help="仅处理前 N 个分类，0 表示全部")
    parser.add_argument("--start-index", type=int, default=1, help="从第 N 个分类开始处理（1-based）")
    parser.add_argument("--images-per-item", type=int, default=3, help="每个商品下载图片数量")
    parser.add_argument("--sleep", type=float, default=0.6, help="每个分类间隔秒数，避免请求过快")
    args = parser.parse_args()

    xls_path = Path(args.xls)
    output_dir = Path(args.output)
    if not xls_path.exists():
        raise FileNotFoundError(f"文件不存在: {xls_path}")

    pairs = read_unique_category_products(xls_path)
    if args.max_categories > 0:
        pairs = pairs[: args.max_categories]
    print(f"共需处理三级分类数量: {len(pairs)}")

    ok = 0
    for idx, (category, product) in enumerate(pairs, start=1):
        if idx < args.start_index:
            continue
        print(f"\n[{idx}/{len(pairs)}] 分类: {category} | 商品: {product}")
        query = f"{product} 服饰 商品图"
        try:
            urls = search_bing_image_urls(query, max_count=max(20, args.images_per_item * 8))
            if not urls:
                print("  未找到图片链接")
                continue
            cat_dir = output_dir / safe_name(category)
            prefix = safe_name(product)
            downloaded = download_images(urls, cat_dir, prefix, need_count=args.images_per_item)
            if downloaded:
                ok += 1
        except Exception as e:
            print(f"  处理失败: {e}")
        time.sleep(args.sleep)

    print(f"\n完成。成功下载分类数: {ok}/{len(pairs)}")
    print(f"输出目录: {output_dir}")


if __name__ == "__main__":
    main()
