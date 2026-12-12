"""密询来源枚举与逐文件独立复核；不连接数据库或线上服务。"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import zipfile
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
EVIDENCE = ROOT / '文档/项目/密询社交项目/证据'
SKIP_DIRS = {'.git', 'node_modules', 'target', 'dist', '.idea', '.vscode',
             'logs', 'LOG_HOME_IS_UNDEFINED', '__MACOSX', 'unpackage'}


def sha(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def write_json(path: Path, value: object) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')


def inventory(source: Path, archive: Path) -> dict:
    entries = []
    excluded_dirs = []
    for directory, names, files in os.walk(source):
        for name in list(names):
            if name in SKIP_DIRS:
                excluded_dirs.append(Path(directory, name).relative_to(source).as_posix())
                names.remove(name)
        for name in sorted(files):
            p = Path(directory, name)
            if p.is_symlink():
                raise ValueError(f'来源不允许符号链接：{p.relative_to(source)}')
            data = p.read_bytes()
            entries.append({'origin': 'backend', 'source': p.relative_to(source).as_posix(),
                            'size': len(data), 'sourceSha256': sha(data)})
    with zipfile.ZipFile(archive) as z:
        for item in z.infolist():
            if item.is_dir():
                continue
            p = Path(item.filename.replace('\\', '/'))
            if p.is_absolute() or '..' in p.parts or ':' in item.filename:
                raise ValueError('ZIP含不安全路径，停止枚举')
            data = z.read(item)
            entries.append({'origin': 'miniapp', 'source': item.filename,
                            'size': len(data), 'sourceSha256': sha(data)})
    value = {'version': 1, 'backendRoot': str(source), 'miniappZip': str(archive),
             'miniappZipSha256': sha(archive.read_bytes()),
             'excludedGeneratedDirectories': sorted(excluded_dirs), 'entries': entries}
    write_json(EVIDENCE / '来源文件清单.json', value)
    print(json.dumps({'sourceFiles': dict(Counter(e['origin'] for e in entries)),
                      'excludedGeneratedDirectories': len(excluded_dirs)}, ensure_ascii=False))
    return value


APPROVED_AD_REMOVALS = {
    'mixun-master/api/ad.js': 'miniapp/mixun-mobile/api/ad.js',
    'mixun-master/pagesOnw/home/adweb.vue': 'miniapp/mixun-mobile/pagesOnw/home/adweb.vue',
    'mixun-master/utils/mac.js': 'miniapp/mixun-mobile/utils/mac.js',
}


def is_explicit_ad_removal(origin: str, source: str, mapped: dict) -> bool:
    """仅认可用户明确要求删除的三个专属文件，不泛化放过缺失源。"""
    target = APPROVED_AD_REMOVALS.get(source)
    return bool(origin == 'miniapp' and target
                and mapped.get('status') == 'removed_by_user'
                and mapped.get('removedTarget') == target
                and mapped.get('authorization') == '用户明确移除活跃广告链及广告专属设备采集'
                and not (ROOT / target).exists())


def verify() -> int:
    original = json.loads((EVIDENCE / '来源文件清单.json').read_text(encoding='utf-8'))
    manifests = [ROOT / 'ruoyi-backend/ruoyi-mixun/import-manifest.json',
                 ROOT / 'frontend/admin-web/src/views/mixun/import-manifest.json',
                 ROOT / 'miniapp/mixun-mobile/import-manifest.json',
                 EVIDENCE / '补充文件去向.json']
    decisions = {}
    failures = []
    missing_manifests = []
    companion_retention = []
    generated_records = []
    for path in manifests:
        if not path.exists():
            missing_manifests.append(path.relative_to(ROOT).as_posix())
            continue
        payload = json.loads(path.read_text(encoding='utf-8-sig'))
        rows = payload if isinstance(payload, list) else payload.get('entries', [])
        if isinstance(payload, dict):
            companion_retention.extend(payload.get('companionRetention', []))
            generated_records.extend(payload.get('generated', []))
        for row in rows:
            source = row.get('source', '').replace('\\', '/')
            origin = row.get('origin', 'miniapp' if 'miniapp' in path.parts else 'backend')
            key = (origin, source)
            if key in decisions:
                failures.append({'source': source, 'problem': '重复的来源去向记录'})
            decisions[key] = row
    for companion in companion_retention:
        key = companion.get('origin', 'backend'), companion['source']
        original_decision = decisions.get(key)
        if original_decision is None:
            failures.append({'source': key[1], 'problem': '参考保全没有对应的主迁移去向'})
        elif original_decision.get('sourceSha256') != companion.get('sourceSha256'):
            failures.append({'source': key[1], 'problem': '参考保全与主迁移来源哈希不一致'})
        elif not original_decision.get('target'):
            decisions[key] = {**original_decision, 'target': companion['target'],
                              'targetSha256': companion['targetSha256'],
                              'reason': original_decision.get('reason', '') + '；原源码另行脱敏参考保全',
                              'referenceOnly': True}
    by_target = {}
    for key, decision in decisions.items():
        if decision.get('target'):
            normalized = decision['target'].replace('\\', '/').casefold()
            by_target.setdefault(normalized, []).append((key, decision))
    aliases = []
    for target, rows in by_target.items():
        if len(rows) < 2:
            continue
        aliases.append({'target': target, 'sources': [key[1] for key, _ in rows]})
        if len({row.get('sourceSha256') for _, row in rows}) > 1:
            failures.append({'target': target, 'sources': [key[1] for key, _ in rows],
                             'problem': '不同来源内容落到同一Windows目标，需明确保全或拆分避免覆盖'})
    def hash_target(target: str) -> tuple[str, str | None]:
        resolved = (ROOT / target).resolve()
        if not resolved.is_relative_to(ROOT) or not resolved.is_file():
            return target, None
        return target, sha(resolved.read_bytes())

    targets = {item['target'] for item in decisions.values() if item.get('target')}
    targets.update(item['target'] for item in generated_records if item.get('target'))
    with ThreadPoolExecutor(max_workers=8) as pool:
        target_hashes = dict(pool.map(hash_target, sorted(targets)))
    for generated in generated_records:
        target = generated.get('target')
        if not target or target_hashes.get(target) is None:
            failures.append({'target': target, 'problem': '新增适配文件缺失或超出工作区'})
        elif target_hashes[target] != generated.get('targetSha256'):
            failures.append({'target': target, 'problem': '新增适配文件哈希不匹配'})
    uncovered = []
    totals = Counter()
    for row in original['entries']:
        key = row['origin'], row['source']
        mapped = decisions.get(key)
        if not mapped:
            uncovered.append({'origin': key[0], 'source': key[1]})
            continue
        status = mapped.get('status', '')
        totals[status] += 1
        if mapped.get('sourceSha256') != row['sourceSha256']:
            failures.append({'source': key[1], 'problem': '来源哈希不匹配'})
        if not mapped.get('reason'):
            failures.append({'source': key[1], 'problem': '未说明迁移或排除理由'})
        target = mapped.get('target')
        if target:
            resolved = (ROOT / target).resolve()
            if not resolved.is_relative_to(ROOT):
                failures.append({'source': key[1], 'problem': '目标超出工作区'})
            elif not resolved.is_file():
                failures.append({'source': key[1], 'problem': '目标文件缺失', 'target': target})
            elif mapped.get('targetSha256') != target_hashes[target]:
                failures.append({'source': key[1], 'problem': '目标哈希不匹配', 'target': target})
        elif not (status.startswith('excluded') or status.startswith('reused')
                  or is_explicit_ad_removal(key[0], key[1], mapped)):
            failures.append({'source': key[1], 'problem': '未提供目标且未声明排除或复用'})
    known = {(r['origin'], r['source']) for r in original['entries']}
    for key in decisions.keys() - known:
        failures.append({'source': key[1], 'problem': '清单来源不在冻结的源文件集合'})
    report = {'sourceFiles': len(original['entries']), 'decisions': len(decisions), 'generatedFilesChecked': len(generated_records),
              'statuses': dict(totals), 'missingManifests': missing_manifests,
              'uncovered': uncovered, 'failures': failures, 'targetAliases': aliases,
              'pass': not (missing_manifests or uncovered or failures),
              'limitation': '只证明文件覆盖和哈希，不证明编译或业务功能'}
    write_json(EVIDENCE / '源码完整性复核.json', report)
    print(json.dumps({k: v for k, v in report.items() if k not in ('uncovered', 'failures')}, ensure_ascii=False))
    print(f'未解释文件 {len(uncovered)}；校验失败 {len(failures)}')
    return 0 if report['pass'] else 1


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('action', choices=['inventory', 'verify'])
    parser.add_argument('--source', type=Path, default=Path('D:/mixun/app10-15/app'))
    parser.add_argument('--archive', type=Path, default=Path('D:/mixun/mixun-master-front.zip'))
    parser.add_argument('--refresh-source-snapshot', action='store_true',
                        help='明确重建来源基线；常规只读复核不要使用')
    args = parser.parse_args()
    if args.action == 'inventory':
        if (EVIDENCE / '来源文件清单.json').exists() and not args.refresh_source_snapshot:
            raise SystemExit('来源基线已存在，常规请运行verify；拒绝静默覆盖已冻结来源')
        inventory(args.source.resolve(strict=True), args.archive.resolve(strict=True))
    else:
        raise SystemExit(verify())
