"""检查迁入代码的高置信秘密标记，仅报告路径/行号/规则，不打印匹配值。"""
from __future__ import annotations

import json
import os
import re
from pathlib import Path

from source_audit import ROOT, EVIDENCE, write_json

SCOPES = ['ruoyi-backend/ruoyi-mixun', 'ruoyi-backend/_reference/mixun-platform',
          'frontend/admin-web/src/views/mixun', 'frontend/admin-web/src/api/mixun', 'miniapp/mixun-mobile']
TEXT = {'.java', '.source', '.xml', '.js', '.ts', '.vue', '.json', '.yml', '.yaml', '.properties', '.txt', '.md', '.sql', '.plist', '.py', '.sh', '.cmd', '.ps1'}
RULES = {
    'private-key-block': re.compile(r'-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----'),
    'aws-access-key': re.compile(r'\b(?:AKIA|ASIA)[A-Z0-9]{16}\b'),
    'aliyun-access-key': re.compile(r'\bLTAI[A-Za-z0-9]{12,}\b'),
    'hardcoded-jwt': re.compile(r'\beyJ[A-Za-z0-9_-]{15,}\.[A-Za-z0-9_-]{15,}\.[A-Za-z0-9_-]{15,}\b'),
    'credential-assignment': re.compile(r'''(?ix)(?:["']?(?:\w*(?:secret|password|passwd|private[_-]?key|access[_-]?key|api[_-]?key|app[_-]?key|app[_-]?code|sign[_-]?key)\w*)["']?)\s*[:=]\s*["']([^"'\r\n]{8,})["']'''),
    'url-query-credential': re.compile(r'(?i)[?&](?:access_token|token|api[_-]?key|appcode|secret)=([A-Za-z0-9_-]{16,})'),
    'provider-appcode-including-comment': re.compile(r'(?i)\bAPPCODE[ \t]+([A-Za-z0-9]{16,})'),
    'storage-token-literal-fallback': re.compile(r'''(?i)getStorageSync\(\s*["']token\w*["']\s*\)\s*\|\|\s*["']([A-Za-z0-9+/=_-]{16,})["']'''),
    'static-authorization-header': re.compile(r'''(?i)["'](?:Bearer|Basic)\s+([A-Za-z0-9+/=_-]{16,})'''),
    'long-key-literal': re.compile(r'''["'][A-Za-z0-9+/]{180,}={0,2}["']'''),
}
SAFE = re.compile(r'(?i)(?:REDACTED|REMOVED|PLACEHOLDER|CHANGE_ME|YOUR_|process\.env|import\.meta|^[\w.:-]*(?:password|secret|key)$)')


def main() -> int:
    findings = []
    reviewed_non_secrets = []
    count = 0
    for scope in SCOPES:
        directory = ROOT / scope
        if not directory.exists():
            continue
        candidates = []
        for current, names, files in os.walk(directory):
            names[:] = [name for name in names if name not in {'node_modules', 'target', 'dist', '.git', '__pycache__', 'unpackage'}]
            candidates.extend(Path(current) / name for name in files)
        for p in candidates:
            if p.suffix.lower() not in TEXT:
                continue
            rel = p.relative_to(ROOT).as_posix()
            if any(part in {'node_modules', 'target', 'dist', '.git', '__pycache__', 'unpackage'} for part in p.parts):
                continue
            if p.name == 'import-manifest.json':
                continue  # 迁移清单只有哈希与路径，不将哈希误认作密钥。
            count += 1
            text = p.read_text(encoding='utf-8-sig', errors='replace')
            for kind, pattern in RULES.items():
                for match in pattern.finditer(text):
                    value = match.group(1) if kind == 'credential-assignment' else match.group(0)
                    if SAFE.search(value):
                        continue
                    if re.fullmatch(r'\$\{[A-Za-z0-9_.-]+:?\}', value):
                        continue  # 只认可无明文默认值的环境占位；带真实默认值仍需报告。
                    if (kind == 'credential-assignment' and p.suffix == '.vue'
                            and match.start() > 0 and text[match.start() - 1] == ':'
                            and text[match.start():].startswith('password=')):
                        reviewed_non_secrets.append({'path': rel,
                            'line': text.count('\n', 0, match.start()) + 1,
                            'reason': 'Vue的:password动态输入开关表达式，经源码核对不含静态凭据'})
                        continue
                    findings.append({'path': rel, 'line': text.count('\n', 0, match.start()) + 1, 'rule': kind})
    report = {'filesScanned': count, 'findings': findings, 'reviewedNonSecrets': reviewed_non_secrets,
              'limitation': '静态启发式检查，需人工区分字段名、示例值及实际凭据；不证明不存在所有秘密'}
    write_json(EVIDENCE / '迁入源码秘密检查.json', report)
    print(json.dumps({'filesScanned': count, 'findingCount': len(findings)}, ensure_ascii=False))
    for finding in findings[:60]:
        print(json.dumps(finding, ensure_ascii=False))
    return 1 if findings else 0


if __name__ == '__main__':
    raise SystemExit(main())
