"""离线验证源文件覆盖、目标哈希与排除边界；不访问旧服务。"""
import hashlib
import json
from pathlib import Path
import zipfile

root = Path(__file__).resolve().parents[1]
workspace = root.parents[1]
manifest = json.loads((root / 'import-manifest.json').read_text(encoding='utf-8'))
entries = manifest['entries']
errors = []
if len(entries) != manifest['sourceFileCount'] or len({entry['source'] for entry in entries}) != len(entries):
    errors.append('源文件计数不符或存在重复条目')
targets = [entry['target'] for entry in entries if entry['target']]
if len(set(targets)) != len(targets):
    errors.append('多个源文件指向同一目标')
archive = Path(manifest['sourceArchive'])
if archive.is_file():
    if hashlib.sha256(archive.read_bytes()).hexdigest() != manifest['sourceArchiveSha256']:
        errors.append('源压缩包哈希不同')
    with zipfile.ZipFile(archive) as source:
        originals = {entry.filename: entry for entry in source.infolist() if not entry.is_dir()}
        if set(originals) != {entry['source'] for entry in entries}:
            errors.append('源文件覆盖不一致')
        for entry in entries:
            if hashlib.sha256(source.read(entry['source'])).hexdigest() != entry['sourceSha256']:
                errors.append('源哈希不符: ' + entry['source'])
removed_sources = {'mixun-master/api/ad.js', 'mixun-master/pagesOnw/home/adweb.vue', 'mixun-master/utils/mac.js'}
for entry in entries:
    if entry['status'] == 'removed_by_user':
        expected = 'miniapp/mixun-mobile/' + entry['source'].removeprefix('mixun-master/')
        if entry['source'] not in removed_sources or entry.get('removedTarget') != expected or entry['target'] is not None or entry['targetSha256'] is not None or not entry.get('authorization') or not entry.get('reason') or (workspace / expected).exists():
            errors.append('未经批准或记录不完整的用户删除: ' + entry['source'])
        continue
    if entry['status'] == 'excluded':
        if entry['source'] != 'mixun-master/utils/iospay.js':
            errors.append('未经批准排除: ' + entry['source'])
        continue
    target = (workspace / entry['target']).resolve()
    if root not in target.parents:
        errors.append('目标越界: ' + entry['target'])
    elif not target.is_file() or hashlib.sha256(target.read_bytes()).hexdigest() != entry['targetSha256']:
        errors.append('目标缺失或哈希不符: ' + entry['target'])
if errors:
    raise SystemExit('\n'.join(errors))
print(json.dumps({'sourceFiles': len(entries), 'excluded': sum(entry['status'] == 'excluded' for entry in entries), 'removedByUser': sum(entry['status'] == 'removed_by_user' for entry in entries), 'sourceArchiveVerified': archive.is_file(), 'result': 'PASS'}, ensure_ascii=False))
