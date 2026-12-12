"""导入已授权源码包；保留每个 ZIP entry 的归属与字节哈希，不连接任何服务。"""
import hashlib
import json
from pathlib import Path
import re
import sys
import zipfile

ROOT = Path(__file__).resolve().parents[1]
WORKSPACE = ROOT.parents[1]
ARCHIVE = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(r'D:\mixun\mixun-master-front.zip')

def sha(data):
    return hashlib.sha256(data).hexdigest()

def sanitize(text):
    # 原生配置仅保留结构；不得携带原项目账号或 SDK 凭据。
    return re.sub(r'("(?:appkey[^"\n]*|appsecret[^"\n]*|secret|password|privatekey|apikey|AppKey|AppSecret)"\s*:\s*)"[^"\n]*"', r'\1""', text, flags=re.I)

if __name__ == '__main__':
    if (ROOT / 'import-manifest.json').exists():
        raise SystemExit('迁移清单已存在，拒绝覆盖已适配工程；核对请运行 verify-import.py')
    entries = []
    with zipfile.ZipFile(ARCHIVE) as archive:
        for item in archive.infolist():
            relative = item.filename.removeprefix('mixun-master/')
            entry = {'source': item.filename, 'target': None, 'sourceSha256': None, 'targetSha256': None, 'status': 'directory', 'reason': '源目录条目，无独立文件内容'}
            if item.is_dir():
                entries.append(entry)
                continue
            raw = archive.read(item)
            entry['sourceSha256'] = sha(raw)
            if relative == 'utils/iospay.js':
                entry.update(status='excluded', reason='用户批准不迁真实支付 SDK；Apple IAP 调起由模拟订单流程替代，保留源哈希')
                entries.append(entry)
                continue
            if relative.startswith('nativeplugins/'):
                target = ROOT / 'platform-reference' / relative
                entry['reason'] = '保留既有 App 原生能力的来源资源；不装配进微信或当前 App 构建，配置凭据脱敏'
            elif relative == '.hbuilderx/launch.json':
                target = ROOT / 'platform-reference' / relative
                entry['reason'] = '保留来源 IDE 启动参考，不继承原机运行目标'
            elif relative.endswith('copy.vue') or relative == 'pages copy.json' or relative == 'store/index copy.js':
                target = ROOT / 'platform-reference' / 'historical' / relative
                entry['reason'] = '原工程历史副稿完整保留供追溯，不建立第二套运行业务代码'
            else:
                target = ROOT / relative
                entry['reason'] = '完整保留原文件'
            if target.exists():
                raise SystemExit(f'拒绝覆盖已有文件: {target}')
            target.parent.mkdir(parents=True, exist_ok=True)
            data = raw
            if target.suffix.lower() in {'.json', '.js', '.vue', '.md', '.xml', '.plist'}:
                try:
                    text = raw.decode('utf-8-sig')
                    clean = sanitize(text)
                    if clean != text:
                        data = clean.encode('utf-8')
                        entry['reason'] += '；移除原凭据值'
                except UnicodeDecodeError:
                    pass
            target.write_bytes(data)
            entry.update(target=target.relative_to(WORKSPACE).as_posix(), targetSha256=sha(data), status='retained' if data == raw else 'converted')
            entries.append(entry)
    manifest = {'sourceArchive': str(ARCHIVE), 'sourceArchiveSha256': sha(ARCHIVE.read_bytes()), 'zipEntryCount': len(entries), 'sourceFileCount': sum(e['sourceSha256'] is not None for e in entries), 'entries': entries}
    (ROOT / 'import-manifest.json').write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding='utf-8')
    print(json.dumps({'entries': len(entries), 'files': manifest['sourceFileCount'], 'excluded': sum(e['status'] == 'excluded' for e in entries)}))
