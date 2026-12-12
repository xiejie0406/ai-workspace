"""回读构建静态资源，防止动态引用资产被漏拷；仅测量包体，不冒充真机验收。"""
from pathlib import Path
import hashlib
import json
import sys
root = Path(__file__).resolve().parents[1]
platform = sys.argv[1] if len(sys.argv) > 1 else 'mp-weixin'
if platform not in {'mp-weixin', 'h5'}:
    raise SystemExit('未知构建目标')
output = root / 'dist/build' / platform
missing = []
source_files = [p for p in (root / 'static').rglob('*') if p.is_file()]
for source in source_files:
    relative = source.relative_to(root)
    target = output / relative
    if not target.is_file() or hashlib.sha256(source.read_bytes()).digest() != hashlib.sha256(target.read_bytes()).digest():
        missing.append(relative.as_posix())
if missing:
    raise SystemExit(json.dumps({'result': 'FAIL', 'missingOrChanged': missing}, ensure_ascii=False))
all_files = [p for p in output.rglob('*') if p.is_file()]
print(json.dumps({'result': 'PASS', 'platform': platform, 'verifiedStaticFiles': len(source_files), 'staticBytes': sum(p.stat().st_size for p in source_files), 'outputFiles': len(all_files), 'outputBytes': sum(p.stat().st_size for p in all_files)}, ensure_ascii=False))
