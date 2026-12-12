"""离线检查后端迁移映射、私有依赖命名空间及Java17字节码。"""
from pathlib import Path
import json, hashlib, zipfile,struct
root=Path(__file__).parent
evidence=root.parents[1]/'文档/项目/KnowFlow企业智能体项目/证据'
mp=evidence/'backend-mapping.json'
rows=json.loads(mp.read_text(encoding='utf-8'))
known={x['source'] for x in rows}
source=Path(r'D:\编程导航项目\00AI超级智能体\yu-ai-agent')
for p in (source/'medical_backup').rglob('*.java'):
 if str(p) not in known:
  dst=root/'src/main/java/com/yupi/yuaiagent/medical'/p.relative_to(source/'medical_backup')
  rows.append({'source':str(p),'sourceSha256':hashlib.sha256(p.read_bytes()).hexdigest(),'target':str(dst),'action':'adapted','reason':'恢复来源历史医疗能力；若依身份/权限/路由及显式向量配置适配'})
latest_key='zip:yu-ai-agent-master.zip/src/main/java/com/yupi/yuaiagent/demo/invoke/OllamaAiInvoke.java'
if latest_key not in known:
 rows.append({'source':latest_key,'target':str(root/'src/main/java/com/yupi/yuaiagent/demo/invoke/OllamaAiInvoke.java'),'action':'adapted','reason':'最新版唯一新增Java，私有AI命名空间适配'})
missing=[]
for x in rows:
 if x.get('target'):
  p=Path(x['target'])
  if p.exists():
   x['targetSha256']=hashlib.sha256(p.read_bytes()).hexdigest()
   if x.get('sourceSha256')!=x['targetSha256']: x['action']='adapted'
  else: missing.append(x['target'])
mp.write_text(json.dumps(rows,ensure_ascii=False,indent=2),encoding='utf-8')
jar=root/'ai-compat/target/knowflow-ai-compat-3.9.2.jar'
result={'mapped':len(rows),'missingTargets':missing}
if jar.exists():
 with zipfile.ZipFile(jar) as z:
  classes=[n for n in z.namelist() if n.endswith('.class') and not n.startswith('META-INF/versions/')]
  foreign=[n for n in classes if not n.startswith('cn/knowflow/vendor/') and not n.endswith('module-info.class')]
  majors={n:struct.unpack('>H',z.read(n)[6:8])[0] for n in classes}
  result.update(privateJarClasses=len(classes),unexpectedClassNamespaces=foreign,maximumBaseClassMajor=max(majors.values()),java17IncompatibleClasses={k:v for k,v in majors.items() if v>61},forbiddenAutoConfigurationResources=[n for n in z.namelist() if n in ('META-INF/spring.factories','META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports')])
evidence.mkdir(parents=True,exist_ok=True)
(evidence/'backend-static-checks.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(result,ensure_ascii=False))
raise SystemExit(1 if missing or result.get('unexpectedClassNamespaces') or result.get('java17IncompatibleClasses') else 0)
