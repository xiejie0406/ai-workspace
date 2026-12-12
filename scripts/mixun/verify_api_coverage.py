"""以原控制器映射方法核对搬迁覆盖；只读静态检查，不调用接口。"""
from __future__ import annotations

import json
import re
from pathlib import Path

from source_audit import ROOT, EVIDENCE, write_json


def mapped_methods(path: Path) -> set[str]:
    methods = set()
    pending = False
    text = path.read_text(encoding='utf-8-sig', errors='replace')
    text = re.sub(r'/\*.*?\*/', '', text, flags=re.S)
    for line in text.splitlines():
        line = re.sub(r'//.*$', '', line)
        if re.search(r'@(?:Get|Post|Put|Delete|Patch|Request)Mapping\b', line):
            pending = True
        if re.search(r'\b(?:class|interface)\s+\w+', line):
            pending = False
        declaration = re.match(r'\s*public\s+(?:static\s+)?[^=;{}]+?\b(\w+)\s*\(', line)
        if pending and declaration:
            methods.add(declaration.group(1))
            pending = False
    return methods


def main() -> int:
    snapshot = json.loads((EVIDENCE / '来源文件清单.json').read_text(encoding='utf-8'))
    manifest = json.loads((ROOT / 'ruoyi-backend/ruoyi-mixun/import-manifest.json').read_text(encoding='utf-8-sig'))
    original = Path(snapshot['backendRoot'])
    entries = []
    gaps = []
    for item in manifest.get('entries', []):
        source = item['source'].replace('\\', '/')
        if not source.endswith('.java') or not ('/api/' in source or '/web/controller/business/' in source):
            continue
        src = original / source
        before = mapped_methods(src)
        if not before:
            continue
        if item['status'].startswith('excluded'):
            entries.append({'source': source, 'methods': sorted(before), 'status': item['status'], 'reason': item['reason']})
            continue
        target = ROOT / item['target']
        after = mapped_methods(target)
        missing = sorted(before - after)
        result = {'source': source, 'target': item['target'], 'sourceMethods': sorted(before),
                  'targetMethods': sorted(after), 'missingMethods': missing}
        entries.append(result)
        if missing:
            gaps.append({'source': source, 'target': item['target'], 'methods': missing})
    report = {'controllersChecked': len(entries), 'entries': entries, 'gaps': gaps,
              'pass': not gaps, 'limitation': '只核对带请求映射的方法去向，不证明实现语义、权限或业务运行'}
    write_json(EVIDENCE / '接口方法覆盖核对.json', report)
    print(json.dumps({'controllersChecked': len(entries), 'missingMethodGroups': len(gaps)}, ensure_ascii=False))
    for gap in gaps[:30]:
        print(json.dumps(gap, ensure_ascii=False))
    return 1 if gaps else 0


if __name__ == '__main__':
    raise SystemExit(main())
