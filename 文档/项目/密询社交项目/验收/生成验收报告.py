"""从模块唯一 Markdown 正文生成固定报告；不访问业务服务、不改业务结果。"""
from __future__ import annotations

import argparse
from collections import Counter
from dataclasses import dataclass, field
from datetime import datetime, timedelta, timezone
import hashlib
import html
from html.parser import HTMLParser
import json
import os
from pathlib import Path
import re
import sys
from urllib.parse import quote, unquote, urlsplit

ROOT = Path(__file__).resolve().parent
PROJECT = ROOT.parent
COMMON = ROOT / '共同前提与记录约定.md'
RESULTS = ('通过', '未通过', '受阻', '未执行', '不适用')
COLORS = {'通过': 'pass', '未通过': 'fail', '受阻': 'blocked', '未执行': 'pending', '不适用': 'na'}
FIELD = re.compile(r'^- \*\*(.+?)\*\*：\s*(.*)$')
PLACEHOLDER = re.compile(r'^(?:未执行|未采集|待填写|待准备|待登记|尚未|无[，；。]|待实际|待核实)')


@dataclass
class Step:
    title: str
    text: str
    fields: dict[str, str] = field(default_factory=dict)

    @property
    def result(self):
        return enum_value(self.fields.get('步骤结果', ''), RESULTS, self.title)


@dataclass
class Case:
    key: str
    title: str
    text: str
    fields: dict[str, str]
    steps: list[Step]

    @property
    def result(self):
        return aggregate([step.result for step in self.steps])


@dataclass
class Module:
    source: Path
    meta: dict
    text: str
    prefix: str
    suffix: str
    cases: list[Case]

    @property
    def report(self):
        return self.source.with_name('verification-report.html')

    @property
    def result(self):
        return aggregate([case.result for case in self.cases])


def enum_value(value, allowed, where):
    for candidate in sorted(allowed, key=len, reverse=True):
        if re.match(r'^' + re.escape(candidate) + r'(?:[；。\s（(]|$)', value):
            return candidate
    raise ValueError(f'{where}：状态无效或缺失：{value!r}')


def aggregate(values):
    if not values:
        raise ValueError('没有可判定的步骤/业务点，不能生成空报告')
    for value in ('未通过', '受阻', '未执行'):
        if value in values:
            return value
    return '不适用' if all(value == '不适用' for value in values) else '通过'


def parse_fields(text):
    result = {}
    key = None
    for line in text.splitlines():
        match = FIELD.match(line)
        if match:
            key, value = match.groups()
            result[key] = value.strip()
        elif key and line.startswith('  ') and line.strip():
            result[key] += '\n' + line.strip()
        else:
            key = None
    return result


def load_module(source):
    text = source.read_text(encoding='utf-8')
    match = re.search(r'<!-- 模块元数据\s*(\{.*?\})\s*-->', text, re.S)
    if not match:
        raise ValueError(f'{source}：缺模块元数据')
    meta = json.loads(match.group(1))
    heading = re.search(r'^## 三、结果与用户决定\s*$', text, re.M)
    if not heading:
        raise ValueError(f'{source}：缺结果与用户决定章节')
    body, suffix = text[:heading.start()], text[heading.start():]
    matches = list(re.finditer(r'^### \d+\. (.+)$', body, re.M))
    if not matches:
        raise ValueError(f'{source}：没有业务点')
    cases = []
    for index, case_match in enumerate(matches):
        block = body[case_match.start():matches[index + 1].start() if index + 1 < len(matches) else len(body)]
        key_match = re.search(r'<!-- 业务点标识：([^>]+) -->', block)
        if not key_match:
            raise ValueError(f'{source}：{case_match.group(1)} 缺内部稳定标识')
        step_matches = list(re.finditer(r'^#### 步骤 \d+\. (.+)$', block, re.M))
        if not step_matches:
            raise ValueError(f'{source}：{case_match.group(1)} 没有逐步记录')
        steps = []
        for position, step_match in enumerate(step_matches):
            step_text = block[step_match.start():step_matches[position + 1].start() if position + 1 < len(step_matches) else len(block)]
            steps.append(Step(step_match.group(1), step_text, parse_fields(step_text)))
        cases.append(Case(key_match.group(1).strip(), case_match.group(1), block, parse_fields(block[:step_matches[0].start()]), steps))
    return Module(source, meta, text, body[:matches[0].start()], suffix, cases)


def markdown_links(text):
    return [(bool(match.group(1)), match.group(2), match.group(3).strip('<>'))
            for match in re.finditer(r'(!?)\[([^\]]*)\]\(([^)]+)\)', text)]


def local_evidence(source, url):
    parsed = urlsplit(url)
    if parsed.scheme or parsed.netloc:
        raise ValueError(f'{source}：实际证据必须是项目内本地文件，不接受远程/临时外部链接')
    target = (source.parent / unquote(parsed.path)).resolve()
    if not target.is_relative_to(PROJECT.resolve()) or not target.is_file():
        raise ValueError(f'{source}：实际证据不存在或不在本项目：{url}')
    return target


def meaningful(value):
    return bool(value.strip()) and not PLACEHOLDER.match(value.strip())


def validate_module(module):
    for case in module.cases:
        scope_decision = case.fields.get('范围决定', '')
        if scope_decision.startswith('按用户决定暂缓供应商接入') and any(step.result in ('通过', '不适用') for step in case.steps):
            raise ValueError(f'{case.title}：用户批准暂缓不等于通过或不适用；恢复接入须先更新明确决定和实际条件')
        required_case = ('验收前提', '来源与实现', '小程序入口', '管理端入口', '同一记录关联', '规则和独立预期')
        for name in required_case:
            if not case.fields.get(name):
                raise ValueError(f'{module.source} / {case.title}：缺{name}')
        for step in case.steps:
            f = step.fields
            for name in ('操作与输入', '预期与核对方法', '应截图位置/替代记录', '实际输入与观察', '执行时间与执行者', '数据核对', '步骤产物及下一步', '步骤结果', '执行归属', '截图状态', '截图和记录', '截图回读', '沿用信息', '继续条件', '不适用依据'):
                if name not in f:
                    raise ValueError(f'{module.source} / {case.title} / {step.title}：缺{name}')
            result = step.result
            screenshot = enum_value(f['截图状态'], ('待截图', '已截图', '截图阻塞', '不适用'), step.title)
            scope = enum_value(f['执行归属'], ('未执行', '本次执行', '沿用'), step.title)
            if result == '不适用' and not meaningful(f['不适用依据']):
                raise ValueError(f'{step.title}：不适用缺少明确依据')
            if result == '未通过' and not meaningful(f['实际输入与观察']):
                raise ValueError(f'{step.title}：未通过必须保留真实观察，不用源代码猜测冒充执行')
            if result != '通过':
                continue
            if scope == '未执行':
                raise ValueError(f'{step.title}：未执行不能判通过')
            for name in ('实际输入与观察', '执行时间与执行者', '数据核对', '步骤产物及下一步'):
                if not meaningful(f[name]):
                    raise ValueError(f'{step.title}：通过但{name}仍为占位')
            if not meaningful(case.fields['同一记录关联']):
                raise ValueError(f'{case.title}：通过但未登记同一记录/关联样本')
            if scope == '沿用' and not meaningful(f['沿用信息']):
                raise ValueError(f'{step.title}：沿用须注明原版本、条件、时间、证据与理由')
            evidence = markdown_links(f['截图和记录'])
            if screenshot == '已截图':
                images = [url for is_image, _, url in evidence if is_image]
                if not images or not meaningful(f['截图回读']):
                    raise ValueError(f'{step.title}：通过但缺真实截图/逐张回读记录')
                for url in images:
                    local_evidence(module.source, url)
            elif screenshot == '不适用':
                if '无界面' not in f['应截图位置/替代记录'] or not evidence:
                    raise ValueError(f'{step.title}：仅无界面步骤可用已存在的替代记录')
                for _, _, url in evidence:
                    local_evidence(module.source, url)
            else:
                raise ValueError(f'{step.title}：必要截图未齐不能通过')


def summary_items(module):
    steps = [step for case in module.cases for step in case.steps]
    deferred = [case for case in module.cases if case.fields.get('范围决定', '').startswith(('按用户决定暂缓供应商接入', '按用户决定本轮先做H5'))]
    current = [(case, step) for case in module.cases if case not in deferred for step in case.steps if step.result not in ('通过', '不适用')]
    first = current[0] if current else None
    scope_counts = Counter(enum_value(step.fields['执行归属'], ('未执行', '本次执行', '沿用'), step.title) for step in steps)
    cases = Counter(case.result for case in module.cases)
    all_results = '；'.join(f'{value}{cases.get(value, 0)}项' for value in RESULTS)
    place = f'待从「{first[0].title}」的「{first[1].title}」继续。' if first else ('本轮可执行步骤已有记录，批准暂缓分支仍保留未执行。' if deferred else '全部纳入步骤已有结论，仍须核对截图和用户决定。')
    continuation = first[1].fields['继续条件'] if first else '核对完整结果及报告后，由用户决定是否接受；新权限仍按授权范围执行。'
    decision = parse_fields(module.suffix).get('用户决定', '待确认。')
    image_count = sum(enum_value(step.fields['截图状态'], ('待截图', '已截图', '截图阻塞', '不适用'), step.title) == '已截图' for step in steps)
    return [
        ('范围及当前位置', f'{module.meta["scope"]} {place}'),
        ('本次完成与沿用', f'本次执行步骤{scope_counts.get("本次执行", 0)}项；沿用步骤{scope_counts.get("沿用", 0)}项；{all_results}。技术检查不计业务通过。'),
        ('未完成与继续条件', f'{continuation} 批准暂缓供应商/平台业务点{len(deferred)}项单列，不计通过，也不与实际环境受阻混同。'),
        ('业务影响与分开判定', f'业务：{module.result}；已有截图步骤{image_count}/{len(steps)}。迁移与技术事实见已有核对记录，不能代替本模块业务。用户决定：{decision}'),
        ('唯一正文与固定报告', '[本模块验收正文](验收记录.md)；[固定报告](verification-report.html)；[项目验收导航](../README.md)。'),
        ('接续安排', parse_fields(module.suffix).get('模块接续', '尚未开始下一模块；先核实当前待验步骤前提，再按项目导航接续。')),
    ]


def refresh_summary(module):
    bullets = '\n'.join(f'{index}. **{title}**：{value}' for index, (title, value) in enumerate(summary_items(module), 1))
    summary = '## 一、当前位置与六项交付\n\n' + bullets + '\n\n> 本摘要由下方逐步记录汇总生成，不单独维护结果。\n'
    pattern = r'<!-- 模块摘要开始 -->.*?<!-- 模块摘要结束 -->'
    if not re.search(pattern, module.text, re.S):
        raise ValueError(f'{module.source}：缺摘要占位标记')
    return re.sub(pattern, lambda _: '<!-- 模块摘要开始 -->\n' + summary + '<!-- 模块摘要结束 -->', module.text, flags=re.S)


def converted_url(url, source, output):
    url = url.strip('<>')
    parsed = urlsplit(url)
    if parsed.scheme in ('http', 'https', 'mailto') or url.startswith('#'):
        return html.escape(url, quote=True)
    if parsed.scheme or parsed.netloc:
        raise ValueError(f'报告不支持的链接：{url}')
    target = (source.parent / unquote(parsed.path)).resolve()
    relative = Path(os.path.relpath(target, output.parent)).as_posix()
    return html.escape(quote(relative, safe='/:.%') + (('#' + parsed.fragment) if parsed.fragment else ''), quote=True)


def inline(text, source, output):
    tokens = []
    def token(value):
        tokens.append(value)
        return f'\x00{len(tokens)-1}\x00'
    def link(match):
        image, label, url = match.groups()
        href = converted_url(url, source, output)
        if image:
            return token(f'<figure><a href="{href}"><img loading="lazy" src="{href}" alt="{html.escape(label, quote=True)}"></a><figcaption>{html.escape(label)} · 点击原图</figcaption></figure>')
        return token(f'<a href="{href}">{html.escape(label)}</a>')
    text = re.sub(r'(!?)\[([^\]]*)\]\(([^)]+)\)', link, text)
    text = re.sub(r'`([^`]+)`', lambda m: token('<code>' + html.escape(m.group(1)) + '</code>'), text)
    text = html.escape(text)
    text = re.sub(r'\*\*(.+?)\*\*', r'<strong>\1</strong>', text)
    return re.sub(r'\x00(\d+)\x00', lambda m: tokens[int(m.group(1))], text)


def markdown(text, source, output):
    text = re.sub(r'<!--.*?-->', '', text, flags=re.S)
    result, paragraph = [], []
    listing = None
    code = None
    table = False
    def flush():
        if paragraph:
            result.append('<p>' + inline(' '.join(paragraph), source, output) + '</p>')
            paragraph.clear()
    def close_list():
        nonlocal listing
        if listing:
            result.append(f'</{listing}>')
            listing = None
    for line in text.splitlines():
        if line.startswith('```'):
            flush(); close_list()
            if code is None: code = []
            else:
                result.append('<pre><code>' + html.escape('\n'.join(code)) + '</code></pre>'); code = None
            continue
        if code is not None:
            code.append(line); continue
        if line.startswith('|'):
            flush(); close_list()
            if re.match(r'^\|[\s:|-]+\|$', line): continue
            if not table: result.append('<div class="table-scroll"><table>'); table = True
            cells = line.strip().strip('|').split('|')
            result.append('<tr>' + ''.join('<td>' + inline(cell.strip(), source, output) + '</td>' for cell in cells) + '</tr>')
            continue
        if table:
            result.append('</table></div>'); table = False
        heading = re.match(r'^(#{1,6})\s+(.+)$', line)
        if heading:
            flush(); close_list(); size = len(heading.group(1))
            result.append(f'<h{size}>' + inline(heading.group(2), source, output) + f'</h{size}>'); continue
        bullet = re.match(r'^(?:- |\d+\. )(.+)$', line)
        if bullet:
            flush(); kind = 'ul' if line.startswith('- ') else 'ol'
            if listing != kind: close_list(); listing = kind; result.append(f'<{kind}>')
            result.append('<li>' + inline(bullet.group(1), source, output) + '</li>'); continue
        if line.startswith('> '):
            flush(); close_list(); result.append('<blockquote>' + inline(line[2:], source, output) + '</blockquote>'); continue
        if not line.strip():
            flush(); close_list(); continue
        close_list(); paragraph.append(line.strip())
    flush(); close_list()
    if table: result.append('</table></div>')
    if code is not None: raise ValueError(f'{source}：代码围栏未闭合')
    return '\n'.join(result)


CSS = '''
:root{color-scheme:light;--ink:#263142;--muted:#647084;--line:#e1e5ec;--accent:#605084;--bg:#f5f6fa}*{box-sizing:border-box}body{margin:0;background:var(--bg);color:var(--ink);font:15px/1.8 system-ui,"Microsoft YaHei",sans-serif}a{color:var(--accent);text-decoration:none}a:hover{text-decoration:underline}header,main,footer{max-width:1160px;margin:auto;padding:24px}header{padding-top:38px}h1{font-size:30px;line-height:1.4;margin:8px 0 12px}h2{font-size:22px;margin:28px 0 14px}h3{font-size:19px;margin:14px 0}h4{font-size:16px;background:#f3f0f8;border-left:3px solid var(--accent);padding:9px 12px;margin-top:24px}p{margin:10px 0}li{margin:7px 0;overflow-wrap:anywhere}code{font:13px/1.6 Consolas,monospace;background:#eef0f5;padding:2px 5px;border-radius:4px;overflow-wrap:anywhere}pre{overflow:auto;padding:14px;background:#eef0f5;border-radius:8px}blockquote{margin:16px 0;padding:12px 16px;background:#fff8e8;border-left:4px solid #d9ae52;color:#655127}.panel,.case,details.common{background:white;border:1px solid var(--line);border-radius:12px;padding:22px;margin:16px 0;box-shadow:0 2px 10px #1d254005}.case-head{display:flex;justify-content:space-between;gap:12px;align-items:center}.badge{display:inline-flex;padding:3px 10px;border-radius:20px;font-size:13px;white-space:nowrap;background:#e9ecf1;color:#526075}.badge.pass{background:#e3f4e8;color:#25663b}.badge.fail{background:#fae7e8;color:#9c2938}.badge.blocked{background:#fff1d9;color:#8b5d15}.badge.na{background:#edf0f7;color:#667084}.metrics{display:grid;grid-template-columns:repeat(5,1fr);gap:10px}.metric{background:white;border:1px solid var(--line);padding:12px;border-radius:9px}.metric b{display:block;font-size:22px}.muted{color:var(--muted);font-size:13px}.toolbar{display:flex;gap:8px;flex-wrap:wrap;margin:18px 0}.toolbar button{background:white;border:1px solid var(--line);border-radius:18px;padding:6px 12px;cursor:pointer;color:var(--ink)}.toolbar button.active{background:var(--accent);color:white}table{border-collapse:collapse;width:100%;font-size:14px}td{border:1px solid var(--line);padding:10px;text-align:left;vertical-align:top}tr:first-child{background:#f3f1f8;font-weight:600}.table-scroll{overflow:auto}figure{margin:16px 0;padding:10px;background:#f7f8fb;border:1px solid var(--line);border-radius:8px}figure img{display:block;max-width:100%;height:auto;margin:auto}figcaption{color:var(--muted);font-size:13px;text-align:center}summary{cursor:pointer;font-weight:600}footer{color:var(--muted);font-size:13px}.module-link{display:block;font-size:19px;font-weight:600;margin-bottom:6px}[hidden]{display:none!important}@media(max-width:700px){header,main,footer{padding:16px}.metrics{grid-template-columns:repeat(3,1fr)}.panel,.case,details.common{padding:16px}h1{font-size:24px}}@media print{body{background:white}.toolbar{display:none}header,main,footer{max-width:none}.case{break-inside:avoid;box-shadow:none}}
'''


def document(title, body, fingerprint):
    return '<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="record-fingerprint" content="' + fingerprint + '"><meta name="viewport" content="width=device-width,initial-scale=1"><title>' + html.escape(title) + '</title><style>' + CSS + '</style></head><body>' + body + '</body></html>'


def make_report(module, common):
    counts = Counter(case.result for case in module.cases)
    metrics = ''.join(f'<div class="metric"><span>{value}</span><b>{counts.get(value, 0)}</b></div>' for value in RESULTS)
    notice = '验收准备：业务尚未执行。' if all(step.result == '未执行' for case in module.cases for step in case.steps) else '当前结论仅覆盖正文已记录的实际步骤及证据。'
    top = f'<header><p class="muted">密询社交项目 · 独立模块固定报告</p><h1>{html.escape(module.meta["title"])}</h1><p>{html.escape(notice)} 构建、接口检查与业务结果分别记录。</p><div class="metrics">{metrics}</div></header>'
    cards = []
    for case in module.cases:
        decision = case.fields.get('范围决定', '')
        pause = '<span class="badge blocked">供应商接入按用户决定暂缓</span>' if decision.startswith('按用户决定暂缓供应商接入') else ('<span class="badge blocked">本轮先做H5，平台待后续条件</span>' if decision.startswith('按用户决定本轮先做H5') else '')
        cards.append(f'<article class="case" data-result="{case.result}"><div class="case-head"><span class="badge {COLORS[case.result]}">{case.result}</span>{pause}</div>' + markdown(case.text, module.source, module.report) + '</article>')
    buttons = ''.join(f'<button type="button" data-filter="{name}">{name}</button>' for name in ('全部',) + RESULTS)
    prefix = re.sub(r'^# .+\n', '', module.prefix, count=1)
    body = top + '<main><section class="panel">' + markdown(prefix, module.source, module.report) + '</section><details class="common"><summary>共同环境、角色、样本与记录约定</summary>' + markdown(common, COMMON, module.report) + '</details><div class="toolbar">' + buttons + '</div>' + ''.join(cards) + '<section class="panel">' + markdown(module.suffix, module.source, module.report) + '</section></main>'
    stamp = datetime.now(timezone(timedelta(hours=8))).strftime('%Y-%m-%d %H:%M:%S 中国标准时间')
    body += '<footer>本报告由同目录验收记录原位生成，未另行维护业务状态。生成时间：' + stamp + '。不得把报告存在、技术检查或用户未回复视为业务通过与用户接受。</footer>'
    body += '''<script>document.querySelectorAll('[data-filter]').forEach(button=>button.addEventListener('click',()=>{document.querySelectorAll('[data-filter]').forEach(b=>b.classList.toggle('active',b===button));document.querySelectorAll('.case').forEach(card=>{card.hidden=button.dataset.filter!=='全部'&&card.dataset.result!==button.dataset.filter})}));</script>'''
    fingerprint = hashlib.sha256((module.text + '\n' + common).encode('utf-8')).hexdigest()
    return document(module.meta['title'] + '业务验收报告', body, fingerprint)


class HtmlCheck(HTMLParser):
    VOID = {'area', 'base', 'br', 'col', 'embed', 'hr', 'img', 'input', 'link', 'meta', 'param', 'source', 'track', 'wbr'}
    def __init__(self, output):
        super().__init__(); self.output = output; self.stack = []; self.links = []
        self.case_results = []
    def handle_starttag(self, tag, attrs):
        if tag not in self.VOID: self.stack.append(tag)
        if tag == 'article':
            values = dict(attrs)
            if 'data-result' in values: self.case_results.append(values['data-result'])
        for name, value in attrs:
            if name in ('href', 'src') and value: self.links.append(value)
    def handle_endtag(self, tag):
        if tag in self.VOID: return
        if not self.stack or self.stack.pop() != tag: raise ValueError(f'{self.output}：HTML标签未配对：{tag}')
    def finish(self, generated):
        if self.stack: raise ValueError(f'{self.output}：HTML标签未闭合')
        for url in self.links:
            parsed = urlsplit(html.unescape(url))
            if parsed.scheme or parsed.netloc or not parsed.path: continue
            target = (self.output.parent / unquote(parsed.path)).resolve()
            if not target.exists() and target not in generated: raise ValueError(f'{self.output}：链接目标不存在：{url}')


def make_index(modules, common):
    output = ROOT / '验收总览.html'
    body = '<header><p class="muted">密询社交项目</p><h1>业务验收导航</h1><p>本页只导航和汇总，各模块完整过程与证据在自己的固定报告。当前结果来自模块唯一正文，技术通过不计业务通过。</p></header><main>'
    for module in modules:
        counts = Counter(case.result for case in module.cases)
        link = quote(Path(os.path.relpath(module.report, ROOT)).as_posix(), safe='/')
        summary = next((value for title, value in summary_items(module) if title == '未完成与继续条件'), '')
        body += '<section class="panel"><a class="module-link" href="' + link + '">' + html.escape(str(module.meta['order']) + '. ' + module.meta['title']) + '</a><span class="badge ' + COLORS[module.result] + '">' + module.result + '</span><p>' + html.escape('；'.join(f'{value}{counts.get(value,0)}项' for value in RESULTS)) + '</p><p>' + html.escape(summary) + '</p></section>'
    body += '<p><a href="README.md">验收入口正文</a> · <a href="共同前提与记录约定.md">共同前提</a> · <a href="../README.md">项目入口</a></p></main><footer>页面/接口/数据/截图和用户接受分别记录；未执行项保留未执行，不预先记通过。</footer>'
    fingerprint = hashlib.sha256(('\n'.join(module.text for module in modules) + common).encode('utf-8')).hexdigest()
    return document('密询业务验收导航', body, fingerprint)


def generate(check_only=False):
    modules = sorted((load_module(path) for path in ROOT.glob('*/验收记录.md')), key=lambda item: item.meta['order'])
    loaded = {module.source: module.text for module in modules}
    if not modules: raise ValueError('尚无模块正文')
    keys = [case.key for module in modules for case in module.cases]
    if len(keys) != len(set(keys)): raise ValueError('业务点内部标识重复')
    for module in modules: validate_module(module)
    common = COMMON.read_text(encoding='utf-8')
    rewritten = {module.source: refresh_summary(module) for module in modules}
    # 摘要仍由同一份逐步记录派生；先在内存验证全部页面，再改写任何产物。
    prepared = []
    for module in modules:
        changed = rewritten[module.source]
        old_summary = re.search(r'<!-- 模块摘要开始 -->.*?<!-- 模块摘要结束 -->', module.prefix, re.S)
        new_summary = re.search(r'<!-- 模块摘要开始 -->.*?<!-- 模块摘要结束 -->', changed, re.S)
        if old_summary and new_summary: module.prefix = module.prefix[:old_summary.start()] + new_summary.group() + module.prefix[old_summary.end():]
        module.text = changed
        prepared.append((module.report, make_report(module, common)))
    prepared.append((ROOT / '验收总览.html', make_index(modules, common)))
    generated = {path.resolve() for path, _ in prepared}
    for path, text in prepared:
        checker = HtmlCheck(path); checker.feed(text); checker.close(); checker.finish(generated)
        if check_only:
            if not path.is_file(): raise ValueError(f'{path}：固定报告尚未生成')
            existing = path.read_text(encoding='utf-8')
            old = re.search(r'<meta name="record-fingerprint" content="([a-f0-9]+)">', existing)
            current = re.search(r'<meta name="record-fingerprint" content="([a-f0-9]+)">', text)
            if not old or old.group(1) != current.group(1): raise ValueError(f'{path}：报告与唯一正文不同步，请原位生成')
            actual_check = HtmlCheck(path); actual_check.feed(existing); actual_check.close(); actual_check.finish(generated)
            if Counter(actual_check.case_results) != Counter(checker.case_results): raise ValueError(f'{path}：报告业务结果与正文不符')
    if not check_only:
        if COMMON.read_text(encoding='utf-8') != common or any(path.read_text(encoding='utf-8') != text for path, text in loaded.items()):
            raise ValueError('正文正在被其他执行者修改，拒绝覆盖；请按最新内容重新生成')
        for path, text in rewritten.items(): path.write_text(text, encoding='utf-8')
        for path, text in prepared: path.write_text(text, encoding='utf-8')
    counts = Counter(case.result for module in modules for case in module.cases)
    print(json.dumps({'模式': '只读检查' if check_only else '原位生成', '模块': len(modules), '业务点': len(keys), '步骤': sum(len(case.steps) for module in modules for case in module.cases), '业务结果': dict(counts), 'HTML静态结构和本地链接': '通过', '浏览器视觉检查': '需实际打开报告另行记录，不能由本生成命令证明'}, ensure_ascii=False))


if __name__ == '__main__':
    sys.stdout.reconfigure(encoding='utf-8')
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true', help='只读核对，不生成或刷新任何文件')
    args = parser.parse_args()
    generate(args.check)
