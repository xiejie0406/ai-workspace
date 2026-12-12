"""补齐非活跃平台源码的去向；不复制旧平台到运行类路径。"""
from __future__ import annotations

import json
import re
from pathlib import Path

from source_audit import ROOT, EVIDENCE, sha, write_json

SOURCE_EXTS = {'.java', '.js', '.ts', '.vue', '.xml', '.html', '.css', '.scss', '.less',
               '.json', '.bat', '.cmd', '.sh', '.ps1', '.txt', '.md', '.sql', '.properties', '.yml', '.yaml'}
SENSITIVE = re.compile(r'(?:password|passwd|secret|private[_-]?key|access[_-]?key|api[_-]?key|app[_-]?key|sign[_-]?key|authorization)', re.I)
STRING = re.compile(r'"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'')


def scrub(text: str) -> tuple[str, int]:
    """保守清除秘密赋值与内嵌私钥；记录转换，不输出原值。"""
    changes = 0
    text, count = re.subn(r'-----BEGIN [^-]*PRIVATE KEY-----.*?-----END [^-]*PRIVATE KEY-----',
                          '[REMOVED_PRIVATE_KEY]', text, flags=re.S)
    changes += count
    lines = []
    for line in text.splitlines(keepends=True):
        if SENSITIVE.search(line) and ('=' in line or ':' in line or 'set' in line):
            def replace(match: re.Match) -> str:
                nonlocal changes
                literal = match.group(0)
                value = literal[1:-1]
                if value.startswith('${') and value.endswith('}'):
                    name, separator, default = value[2:-1].partition(':')
                    if separator and default:
                        changes += 1
                        return literal[0] + '${' + name + ':}' + literal[-1]
                    return literal
                if not value or value.lower() in ('password', 'secret'):
                    return literal
                # 类型/字段注解字符串也可能替换，参考源不参与编译；优先保证秘密不入仓。
                changes += 1
                return literal[0] + '[REDACTED]' + literal[-1]
            line = STRING.sub(replace, line)
        # 单行长RSA/密钥字面量，不复制到参考工程。
        line, count = re.subn(r'(["\'])[A-Za-z0-9+/]{180,}={0,2}\1', '"[REDACTED_LONG_KEY]"', line)
        changes += count
        lines.append(line)
    return ''.join(lines), changes


def main() -> None:
    snapshot = json.loads((EVIDENCE / '来源文件清单.json').read_text(encoding='utf-8'))
    known = {}
    for rel in ['ruoyi-backend/ruoyi-mixun/import-manifest.json',
                'frontend/admin-web/src/views/mixun/import-manifest.json',
                'miniapp/mixun-mobile/import-manifest.json']:
        p = ROOT / rel
        if not p.is_file():
            raise SystemExit(f'先完成主迁移清单：{rel}')
        payload = json.loads(p.read_text(encoding='utf-8-sig'))
        for row in payload.get('entries', []):
            origin = row.get('origin', 'miniapp' if rel.startswith('miniapp') else 'backend')
            known[(origin, row['source'].replace('\\', '/'))] = row
    source_root = Path(snapshot['backendRoot'])
    entries = []
    companions = []
    reference = ROOT / 'ruoyi-backend/_reference/mixun-platform'
    for row in snapshot['entries']:
        existing = known.get((row['origin'], row['source']))
        if existing and row['origin'] == 'miniapp':
            continue
        if existing and (existing.get('target') or existing.get('status') == 'excluded-real-payment'):
            continue
        if existing and re.search(r'/service/pay/(?:config/|WxPayServiceFactory)', row['source']):
            continue  # 真实通道配置/工厂不作为参考带入，主清单须明确真实支付排除。
        if row['origin'] != 'backend':
            raise SystemExit(f'小程序清单缺来源：{row["source"]}')
        rel = Path(row['source'])
        src = source_root / rel
        raw = src.read_bytes()
        if sha(raw) != row['sourceSha256']:
            raise SystemExit(f'来源搬迁期间变化：{row["source"]}')
        decision = {**row, 'status': '', 'target': None, 'targetSha256': None, 'reason': ''}
        if rel.suffix.lower() in {'.crt', '.pem', '.p12', '.pfx', '.jks', '.keystore', '.key'}:
            decision.update(status='excluded-secret', reason='证书/密钥不迁入；真实支付暂不搬，原来源不变')
        elif re.search(r'(?:ApplePay|AlipayCallback|WxPayCallback|TikTokPayCallback|AlipayUtil|WeChatPayUtil)', rel.name, re.I):
            decision.update(status='excluded-real-payment', reason='用户明确暂不迁移真实支付通道；业务订单由模拟实现承接')
        elif rel.suffix.lower() in {'.yml', '.yaml', '.properties'}:
            # 原环境配置字段保全，值不复制；目标配置由密询模块维护。
            text = raw.decode('utf-8-sig', errors='replace')
            keys = [m.group(1).strip() for m in re.finditer(r'^\s*([\w.\-]+)\s*[:=]', text, re.M)]
            data = (json.dumps({'source': row['source'], 'keys': keys,
                                'note': '原环境值不迁移，禁止直接连接原线上服务'}, ensure_ascii=False, indent=2) + '\n').encode()
            dst = reference / (row['source'] + '.keys.json')
            decision.update(status='reference-config-keys', reason='保留原配置字段，排除原账号/秘密/线上地址，目标使用独立安全配置')
        elif rel.suffix.lower() == '.sql':
            text = raw.decode('utf-8-sig', errors='replace')
            ddl = re.findall(r'(?ims)^\s*(?:CREATE TABLE\b.*?;|ALTER TABLE\b.*?;|CREATE (?:UNIQUE )?INDEX\b.*?;)', text)
            data = ('-- 仅保留旧结构参考，未执行；原结构与当前业务不匹配。\n' + '\n\n'.join(ddl) + '\n').encode('utf-8')
            dst = reference / row['source']
            decision.update(status='reference-schema-only', reason='旧表结构仅参考；原用户INSERT和运营数据不搬、不执行')
        elif rel.suffix.lower() in {'.jar', '.class', '.log', '.pid', '.iml', '.zip', '.rar'}:
            decision.update(status='excluded-generated-or-dependency', reason='编译物、日志或第三方依赖包；业务源码另有逐项去向，依赖通过目标构建解析')
        elif rel.suffix.lower() in SOURCE_EXTS or rel.name in {'.gitignore', 'LICENSE', 'LICENSE.txt'}:
            text = raw.decode('utf-8-sig', errors='replace')
            text, count = scrub(text)
            data = text.encode('utf-8') if count else raw
            dst = reference / row['source']
            decision.update(status='reference-platform-transformed' if count else 'reference-platform',
                            reason=('旧平台/构建/差异源码完整保留但不参与运行，目标复用当前若依；敏感字面量已脱敏' if count else
                                    '旧平台/构建/差异源码保全，不参与运行；活跃业务已在目标模块，禁止覆盖当前平台'))
        else:
            # 其余静态二进制也保留，避免静默漏资产；不自动加载或执行。
            data = raw
            dst = reference / row['source']
            decision.update(status='reference-asset', reason='源资源保全，不自动执行；活跃业务资源由主迁移清单登记')
        if decision['target'] is None and decision['status'].startswith('reference'):
            resolved = dst.resolve()
            if not resolved.is_relative_to(reference.resolve()):
                raise ValueError('目标超出指定参考目录')
            dst.parent.mkdir(parents=True, exist_ok=True)
            if dst.exists() and dst.read_bytes() != data:
                # 同一工具重复生成只覆盖自己的清单目标；不触碰其他目标或未知文件。
                previous_path = EVIDENCE / '补充文件去向.json'
                previous = json.loads(previous_path.read_text(encoding='utf-8')).get('entries', []) if previous_path.exists() else []
                owned = next((p for p in previous if p.get('target') == dst.relative_to(ROOT).as_posix()), None)
                if not owned or sha(dst.read_bytes()) != owned.get('targetSha256'):
                    raise SystemExit(f'保护已有修改，目标冲突：{dst.relative_to(ROOT)}')
            dst.write_bytes(data)
            decision.update(target=dst.relative_to(ROOT).as_posix(), targetSha256=sha(data))
        (companions if existing else entries).append(decision)
    write_json(EVIDENCE / '补充文件去向.json', {'entries': entries, 'companionRetention': companions})
    print(json.dumps({'supplementalDecisions': len(entries), 'companionRetention': len(companions)}, ensure_ascii=False))


if __name__ == '__main__':
    main()
