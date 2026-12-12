"""复核原多端路由声明均保留；平台条件行为仍需各平台实际验证。"""
from __future__ import annotations

import json
import re
import zipfile
from collections import Counter

from source_audit import ROOT, EVIDENCE, sha, write_json, is_explicit_ad_removal


def declarations(text: str) -> Counter:
    text = re.sub(r'/\*.*?\*/', '', text, flags=re.S)
    lines = '\n'.join(line for line in text.splitlines() if not line.strip().startswith('//'))
    return Counter((key, path) for key, path in re.findall(r'"(path|root)"\s*:\s*"([^"]+)"', lines))


def main() -> int:
    source = json.loads((EVIDENCE / '来源文件清单.json').read_text(encoding='utf-8'))
    with zipfile.ZipFile(source['miniappZip']) as archive:
        original = archive.read('mixun-master/pages.json')
        original_ad_page = archive.read('mixun-master/pagesOnw/home/adweb.vue')
    target_path = ROOT / 'miniapp/mixun-mobile/pages.json'
    target = target_path.read_bytes()
    before = declarations(original.decode('utf-8-sig'))
    after = declarations(target.decode('utf-8-sig'))
    manifest = json.loads((ROOT / 'miniapp/mixun-mobile/import-manifest.json').read_text(encoding='utf-8'))
    ad_rows = [row for row in manifest['entries'] if row['source'] == 'mixun-master/pagesOnw/home/adweb.vue']
    removed_ad = (len(ad_rows) == 1 and ad_rows[0].get('sourceSha256') == sha(original_ad_page)
                  and is_explicit_ad_removal('miniapp', ad_rows[0]['source'], ad_rows[0]))
    missing, authorized_removed = [], []
    for (key, path), count in (before - after).items():
        item = {'kind': key, 'path': path, 'count': count}
        if removed_ad and (key, path, count) == ('path', 'home/adweb', 1):
            authorized_removed.append({**item, 'source': ad_rows[0]['source'],
                'sourceSha256': ad_rows[0]['sourceSha256'], 'reason': ad_rows[0]['reason']})
        else:
            missing.append(item)
    report = {'sourceEntry': 'mixun-master/pages.json', 'sourceSha256': sha(original),
              'target': target_path.relative_to(ROOT).as_posix(), 'targetSha256': sha(target),
              'uniqueSourcePagePaths': len({path for key, path in before if key == 'path'}),
              'uniqueTargetPagePaths': len({path for key, path in after if key == 'path'}),
              'authorizedRemovedDeclarations': authorized_removed,
              'missingDeclarations': missing, 'pass': not missing,
              'limitation': '仅核对多端path/root声明覆盖；不证明页面实际操作或平台能力'}
    write_json(EVIDENCE / '小程序路由覆盖核对.json', report)
    print(json.dumps({key: value for key, value in report.items() if 'Sha256' not in key}, ensure_ascii=False))
    return 0 if report['pass'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
