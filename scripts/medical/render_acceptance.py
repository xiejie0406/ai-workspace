"""从智慧医疗模块唯一 Markdown 正文生成固定 HTML；不维护第二份结果数据。"""

from __future__ import annotations

import argparse
import html
import re
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
ACCEPTANCE = ROOT / "文档/项目/智慧医疗项目/验收"


def inline(text: str) -> str:
    """只支持正文实际使用的 Markdown 内联格式，原文 HTML 一律转义。"""
    tokens: list[str] = []

    def protect(value: str) -> str:
        tokens.append(value)
        return f"\x00{len(tokens) - 1}\x00"

    def link(match: re.Match) -> str:
        image, label, target = match.groups()
        # 禁止正文构造脚本链接。相对路径、锚点及明确的 http(s) 链接可用。
        if re.match(r"^[a-zA-Z][a-zA-Z0-9+.-]*:", target) and not target.startswith(("http://", "https://")):
            return protect(html.escape(label))
        label, target = html.escape(label), html.escape(target, quote=True)
        if image:
            return protect(f'<figure><a href="{target}"><img src="{target}" alt="{label}" loading="lazy"></a><figcaption>{label}</figcaption></figure>')
        return protect(f'<a href="{target}">{label}</a>')

    text = re.sub(r"`([^`]+)`", lambda m: protect("<code>" + html.escape(m.group(1)) + "</code>"), text)
    text = re.sub(r"(!?)\[([^\]]+)\]\(([^)]+)\)", link, text)
    text = html.escape(text)
    text = re.sub(r"\*\*([^*]+)\*\*", r"<strong>\1</strong>", text)
    return re.sub(r"\x00(\d+)\x00", lambda m: tokens[int(m.group(1))], text)


def markdown(source: str) -> tuple[str, list[tuple[str, str]]]:
    lines = source.splitlines()
    out: list[str] = []
    headings: list[tuple[str, str]] = []
    index = 0
    in_list = False

    def end_list() -> None:
        nonlocal in_list
        if in_list:
            out.append("</ul>")
            in_list = False

    while index < len(lines):
        line = lines[index].strip()
        if not line:
            end_list()
            index += 1
            continue
        if line.startswith("```"):
            end_list()
            index += 1
            code: list[str] = []
            while index < len(lines) and not lines[index].strip().startswith("```"):
                code.append(lines[index])
                index += 1
            out.append("<pre><code>" + html.escape("\n".join(code)) + "</code></pre>")
        elif match := re.match(r"^(#{1,6})\s+(.+)$", line):
            end_list()
            level, title = len(match.group(1)), match.group(2)
            anchor = f"section-{len(headings) + 1}"
            headings.append((anchor, title))
            out.append(f'<h{level} id="{anchor}">{inline(title)}</h{level}>')
        elif line.startswith("|"):
            end_list()
            rows: list[list[str]] = []
            while index < len(lines) and lines[index].strip().startswith("|"):
                cells = [cell.strip() for cell in lines[index].strip().strip("|").split("|")]
                if not all(re.fullmatch(r":?-{2,}:?", cell) for cell in cells):
                    rows.append(cells)
                index += 1
            if rows:
                out.append('<div class="table-scroll"><table><thead><tr>' + "".join("<th>" + inline(cell) + "</th>" for cell in rows[0]) + "</tr></thead><tbody>")
                out.extend("<tr>" + "".join("<td>" + inline(cell) + "</td>" for cell in row) + "</tr>" for row in rows[1:])
                out.append("</tbody></table></div>")
            continue
        elif line.startswith("- ") or re.match(r"^\d+\. ", line):
            if not in_list:
                out.append("<ul>")
                in_list = True
            out.append("<li>" + inline(re.sub(r"^(?:- |\d+\. )", "", line)) + "</li>")
        elif line.startswith(">"):
            end_list()
            out.append("<blockquote>" + inline(line.lstrip("> ")) + "</blockquote>")
        else:
            end_list()
            out.append("<p>" + inline(line) + "</p>")
        index += 1
    end_list()
    return "\n".join(out), headings


def render(path: Path) -> Path:
    source = path.read_text(encoding="utf-8-sig")
    body, headings = markdown(source)
    title = next((line[2:].strip() for line in source.splitlines() if line.startswith("# ")), path.parent.name)
    toc = "".join(f'<li><a href="#{anchor}">{inline(label)}</a></li>' for anchor, label in headings if not re.match(r"步骤 \d", label))
    page = '''<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>''' + html.escape(title) + '''</title><style>
:root{color-scheme:light;font-family:"Microsoft YaHei",system-ui,sans-serif;color:#223247;background:#f3f6fa}body{margin:0;line-height:1.8}header{background:#173a52;color:white;padding:22px max(24px,calc((100% - 1120px)/2))}header a{color:#e6f5ff}main{max-width:1120px;margin:24px auto;background:white;border-radius:12px;padding:32px;box-sizing:border-box}h1{font-size:28px}h2{font-size:23px;border-bottom:2px solid #dbe6ee;padding-bottom:8px;margin-top:36px}h3{font-size:20px;margin-top:30px}h4{font-size:18px}a{color:#176797;overflow-wrap:anywhere}p,li,td{overflow-wrap:anywhere}blockquote{margin:10px 0;padding:10px 16px;border-left:4px solid #c88c29;background:#fff8e9}table{border-collapse:collapse;width:100%;font-size:14px}th,td{border:1px solid #d9e2eb;padding:10px;text-align:left;vertical-align:top}th{background:#eef4f8}.table-scroll{overflow:auto}code{background:#eef2f6;padding:2px 4px;border-radius:3px}pre{overflow:auto;padding:16px;background:#eef2f6}img{max-width:100%;height:auto;border:1px solid #d9e2eb}figure{margin:20px 0}figcaption,footer{color:#607387;font-size:14px}nav ul{columns:2;padding-left:22px}footer{padding-top:24px;border-top:1px solid #d9e2eb}@media(max-width:700px){main{margin:12px;padding:18px}nav ul{columns:1}h1{font-size:24px}}@media print{body{background:white}header,nav{display:none}main{margin:0;padding:0;max-width:none;box-shadow:none}h2,h3,h4{break-after:avoid}img,tr{break-inside:avoid}}
</style></head><body><header>智慧医疗模块验收报告 · <a href="../README.md">项目验收导航</a> · <a href="验收记录.md">唯一正文</a></header><main>
<nav aria-label="报告目录"><details><summary>查看完整业务流程目录</summary><ul>''' + toc + '''</ul></details></nav>''' + body + '''<footer>本报告由同目录《验收记录.md》生成；只以正文中的实际执行、数据和截图证据判定结果。生成文件本身不代表业务通过。</footer></main></body></html>'''
    target = path.with_name("verification-report.html")
    target.write_text(page, encoding="utf-8")
    return target


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--module", help="只更新指定中文模块；默认全部模块")
    args = parser.parse_args()
    paths = [ACCEPTANCE / args.module / "验收记录.md"] if args.module else sorted(ACCEPTANCE.glob("*/验收记录.md"))
    if not paths:
        raise SystemExit("未找到模块验收正文")
    for path in paths:
        print(render(path).relative_to(ROOT))


if __name__ == "__main__":
    main()
