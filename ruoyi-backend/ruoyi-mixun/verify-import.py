"""默认只读检查来源和目标哈希；显式--refresh-reviewed-targets仅更新已审查目标清单。"""
from pathlib import Path
import hashlib,json,sys
D=Path(__file__).resolve().parent;R=D.parents[1];M=D/'import-manifest.json'
data=json.loads(M.read_text('utf-8'));source=Path(data['sourceRoot']);refresh='--refresh-reviewed-targets' in sys.argv
hashfile=lambda p:hashlib.sha256(p.read_bytes()).hexdigest()
if refresh:
 mapping=D/'src/main/java/com/ruoyi/mixun/chat/transport-replacements.json'
 if mapping.exists():
  replacements={Path(x['previousTarget']).relative_to(R).as_posix():x for x in json.loads(mapping.read_text('utf-8'))}
  for e in data['entries']:
   change=replacements.get(e.get('target'))
   if change:
    e['target']=Path(change['target']).relative_to(R).as_posix();e['status']=change['status'];e['reason']+='；'+change['reason']
 for e in data['entries']:
  if e.get('target') and (R/e['target']).exists():e['targetSha256']=hashfile(R/e['target'])
 generated=[]
 imported={e.get('target') for e in data['entries']}
 for folder in [D/'src/main/java',D/'src/main/resources',D/'src/test/java']:
  for p in folder.rglob('*'):
   if p.is_file() and p.relative_to(R).as_posix() not in imported:generated.append({'target':p.relative_to(R).as_posix(),'targetSha256':hashfile(p),'reason':'目标平台迁移适配、新业务补口或定向验证；不冒充原项目已实现功能'})
 for p in [D/'pom.xml',D/'README.md',D/'import-sources.py',D/'verify-import.py']:
  if p.exists():generated.append({'target':p.relative_to(R).as_posix(),'targetSha256':hashfile(p),'reason':'模块装配、配置说明或受保护的来源核对工具'})
 data['generated']=generated
 M.write_text(json.dumps(data,ensure_ascii=False,indent=2),'utf-8')
issues=[]
for e in data['entries']:
 p=source/e['source']
 if not p.exists() or hashfile(p)!=e['sourceSha256']:issues.append({'source':e['source'],'problem':'来源缺失或发生变更'})
 if e.get('target'):
  p=R/e['target']
  if not p.exists():issues.append({'target':e['target'],'problem':'目标缺失'})
  elif hashfile(p)!=e.get('targetSha256'):issues.append({'target':e['target'],'problem':'目标哈希变化，待审查刷新'})
for e in data.get('generated',[]):
 p=R/e['target']
 if not p.exists() or hashfile(p)!=e['targetSha256']:issues.append({'target':e['target'],'problem':'生成文件缺失或哈希变化'})
print(json.dumps({'entries':len(data['entries']),'generated':len(data.get('generated',[])),'issues':issues},ensure_ascii=False))
raise SystemExit(1 if issues else 0)
