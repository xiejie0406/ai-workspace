"""从已核对的医疗源码基线生成独立保全包，避免旧.gitignore忽略锁文件/配置模板。"""
from pathlib import Path
import hashlib
import json
import zipfile

root = Path(__file__).resolve().parents[2]
evidence = root / '文档/项目/智慧医疗项目/证据'
manifest = json.loads((evidence / '原始文件清单.json').read_text('utf-8'))
archive = root / '文档/项目/智慧医疗项目/原始源码/医疗原工程源码包.zip'
archive.parent.mkdir(parents=True, exist_ok=True)

with zipfile.ZipFile(archive, 'w', compression=zipfile.ZIP_DEFLATED) as output:
    for row in manifest['files']:
        data = (root / row['target']).read_bytes()
        if hashlib.sha256(data).hexdigest() != row['targetSha256']:
            raise SystemExit('保全包生成前发现文件变化：' + row['target'])
        entry = zipfile.ZipInfo('medical-v1/' + row['source'], date_time=(2026, 12, 6, 0, 0, 0))
        entry.compress_type = zipfile.ZIP_DEFLATED
        output.writestr(entry, data)

with zipfile.ZipFile(archive) as saved:
    assert len(saved.infolist()) == len(manifest['files'])
    for row in manifest['files']:
        assert hashlib.sha256(saved.read('medical-v1/' + row['source'])).hexdigest() == row['targetSha256']

result = {'date': '2026-12-06', 'archive': archive.relative_to(root).as_posix(),
          'files': len(manifest['files']), 'bytes': archive.stat().st_size,
          'sha256': hashlib.sha256(archive.read_bytes()).hexdigest(),
          'allEntriesVerified': True, 'secrets': '使用已脱敏基线，不含原真实凭据'}
(evidence / '源码保全包.json').write_text(json.dumps(result, ensure_ascii=False, indent=2) + '\n', 'utf-8')
print(json.dumps(result, ensure_ascii=True))
