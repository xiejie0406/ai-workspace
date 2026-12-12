"""更新转换后哈希；核对每个源文件去向，不能用删除源记录掩盖遗漏。"""
import hashlib
import json
import os
from pathlib import Path

root = Path(__file__).resolve().parents[1]
workspace = root.parents[1]
path = root / 'import-manifest.json'
manifest = json.loads(path.read_text(encoding='utf-8'))
directories = manifest.get('directories', [])
files = []
for entry in manifest['entries']:
    if entry['status'] == 'directory':
        directories.append(entry['source'])
        continue
    if entry['target']:
        target = workspace / entry['target']
        if not target.is_file():
            raise SystemExit('缺失迁移文件: ' + entry['target'])
        entry['targetSha256'] = hashlib.sha256(target.read_bytes()).hexdigest()
        if entry['targetSha256'] != entry['sourceSha256']:
            entry['status'] = 'converted'
            if entry['reason'] == '完整保留原文件':
                entry['reason'] = '保留原功能；适配 Vue3、模拟支付、本地端点或脱敏，具体差异见当前源码'
    files.append(entry)
manifest['entries'] = files
if len(files) != manifest['sourceFileCount']:
    raise SystemExit('源文件记录数改变，拒绝刷新；先核对源包与原清单')
manifest['directories'] = sorted(set(directories))
manifest['sourceFileCount'] = len(files)
targets = {e['target'] for e in files}
new_files = []
for directory, subdirs, names in os.walk(root):
    subdirs[:] = [name for name in subdirs if name not in {'node_modules', 'dist', '.git'}]
    for name in names:
        item = Path(directory) / name
        relative = item.relative_to(workspace).as_posix()
        if item != path and relative not in targets:
            new_files.append(relative)
manifest['newFiles'] = sorted(new_files)
path.write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding='utf-8')
print(json.dumps({'sourceFiles': len(files), 'directories': len(manifest['directories']), 'retained': sum(e['status'] == 'retained' for e in files), 'converted': sum(e['status'] == 'converted' for e in files), 'excluded': sum(e['status'] == 'excluded' for e in files)}))
