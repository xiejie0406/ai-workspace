"""核对32个管理端适配器与后端资源入口；不发送网络请求。"""
from __future__ import annotations

import re
from pathlib import Path

from source_audit import ROOT, EVIDENCE, write_json


def main() -> int:
    prefixes = {}
    for path in (ROOT / 'ruoyi-backend/ruoyi-mixun/src/main/java').rglob('*Controller.java'):
        text = path.read_text(encoding='utf-8-sig')
        declaration = re.search(r'\bclass\s+\w+', text)
        if not declaration:
            continue
        header = text[:declaration.start()]
        for mapping in re.finditer(r'@RequestMapping\((.*?)\)', header, re.S):
            for literal in re.findall(r'"([^"]+)"', mapping.group(1)):
                if literal.startswith('/mixun/admin/'):
                    prefixes[literal.rstrip('/')] = path.relative_to(ROOT).as_posix()
    entries = []
    unmatched = []
    for path in sorted((ROOT / 'frontend/admin-web/src/api/mixun').glob('*.js')):
        text = path.read_text(encoding='utf-8-sig')
        urls = sorted(set(re.findall(r'''url:\s*['"]([^'"]+)''', text)))
        calls = []
        for url in urls:
            if not url.startswith('/mixun/admin/'):
                continue
            matches = [prefix for prefix in prefixes if url.rstrip('/') == prefix or url.startswith(prefix + '/')]
            calls.append({'urlLiteral': url, 'controllerPrefixes': matches})
            if not matches:
                unmatched.append({'api': path.relative_to(ROOT).as_posix(), 'urlLiteral': url})
        entries.append({'api': path.relative_to(ROOT).as_posix(), 'calls': calls})
    report = {'apiModules': len(entries), 'controllerPrefixes': prefixes, 'entries': entries,
              'unmatched': unmatched, 'pass': len(entries) == 32 and not unmatched,
              'limitation': '静态核对资源入口，不证明HTTP方法、字段、授权或业务运行；不能代替联机契约测试'}
    write_json(EVIDENCE / '管理端接口入口核对.json', report)
    print(f'管理端适配器 {len(entries)} 个；资源入口 {len(prefixes)} 个；未匹配调用 {len(unmatched)} 个')
    for item in unmatched:
        print(item)
    return 0 if report['pass'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
