#!/usr/bin/env python3
"""
从报价导出的 Excel 中提取 RPA 所需字段：
1) 货号
2) 编号（优先使用“商品编码”列）
3) 本店参考链接

输出一个标准化 Excel，供后续图片抓取 RPA 使用。
"""

from __future__ import annotations

import argparse
from pathlib import Path
from typing import Iterable

import pandas as pd


SCRIPT_DIR = Path(__file__).resolve().parent
DEFAULT_INPUT = SCRIPT_DIR / "input" / "ExportBill_20260424011545.xls"
DEFAULT_OUTPUT = SCRIPT_DIR / "output" / "rpa_source_links.xlsx"


def clean_name(name: str) -> str:
    return "".join(str(name).strip().lower().split())


def pick_column(columns: Iterable[str], candidates: list[str]) -> str | None:
    normalized = {clean_name(c): c for c in columns}
    for candidate in candidates:
        key = clean_name(candidate)
        if key in normalized:
            return normalized[key]
    return None


def clean_cell(value: object) -> str:
    if value is None:
        return ""
    text = str(value).strip()
    if text.lower() == "nan":
        return ""
    return text


def main() -> None:
    parser = argparse.ArgumentParser(description="提取报价表中的货号/编号/本店参考链接，输出新的 RPA 输入表")
    parser.add_argument("--input", type=Path, default=DEFAULT_INPUT, help="输入 .xls/.xlsx 文件路径")
    parser.add_argument("--sheet", default=0, help="工作表名或索引，默认第一个表")
    parser.add_argument("--output", type=Path, default=DEFAULT_OUTPUT, help="输出 xlsx 文件路径")
    parser.add_argument("--keep-duplicates", action="store_true", help="保留重复行（默认会去重）")
    args = parser.parse_args()

    if not args.input.exists():
        raise SystemExit(f"输入文件不存在: {args.input}")

    df = pd.read_excel(args.input, sheet_name=args.sheet, dtype=str)
    if df.empty:
        raise SystemExit("输入表为空，无法提取。")

    code_col = pick_column(df.columns, ["货号", "品号", "sku", "SKU"])
    serial_col = pick_column(df.columns, ["商品编码", "编号", "编码", "货号编码"])
    link_col = pick_column(df.columns, ["本店参考链接", "参考链接", "京东链接", "商品链接", "链接"])

    if not code_col:
        raise SystemExit(f"未找到货号列。现有列: {list(df.columns)}")
    if not serial_col:
        raise SystemExit(f"未找到编号列（例如 商品编码/编号）。现有列: {list(df.columns)}")
    if not link_col:
        raise SystemExit(f"未找到链接列（例如 本店参考链接）。现有列: {list(df.columns)}")

    result = pd.DataFrame(
        {
            "货号": df[code_col].map(clean_cell),
            "编号": df[serial_col].map(clean_cell),
            "本店参考链接": df[link_col].map(clean_cell),
            "原始行号": df.index + 2,  # Excel 中首行通常是表头
        }
    )

    result = result[
        (result["货号"] != "")
        | (result["编号"] != "")
        | (result["本店参考链接"] != "")
    ].copy()

    if not args.keep_duplicates:
        result = result.drop_duplicates(subset=["货号", "编号", "本店参考链接"], keep="first")

    result.insert(0, "序号", range(1, len(result) + 1))

    args.output.parent.mkdir(parents=True, exist_ok=True)
    result.to_excel(args.output, index=False)

    csv_path = args.output.with_suffix(".csv")
    result.to_csv(csv_path, index=False, encoding="utf-8-sig")

    print(f"输入文件: {args.input}")
    print(f"读取工作表: {args.sheet}")
    print(f"识别列: 货号={code_col}, 编号={serial_col}, 链接={link_col}")
    print(f"输出文件: {args.output}")
    print(f"CSV副本: {csv_path}")
    print(f"记录数: {len(result)}")


if __name__ == "__main__":
    main()
