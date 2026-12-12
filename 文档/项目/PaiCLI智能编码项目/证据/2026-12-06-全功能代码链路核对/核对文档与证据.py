from pathlib import Path
import hashlib, json, re
from urllib.parse import unquote

OUT=Path(__file__).resolve().parent
ROOT=OUT.parents[4]
PROJECT=ROOT/'文档/项目/PaiCLI智能编码项目'
if '版本：2.1' in (PROJECT/'设计附录/原功能与目标对应表.md').read_text(encoding='utf-8-sig'):
    raise SystemExit('此脚本绑定修复前源码基线，保留原证据不覆盖；修复后请运行汇总九项修复.py。')
docs=[PROJECT/'设计附录/原功能与目标对应表.md',PROJECT/'逐模块核对入口.md',PROJECT/'开发记录/2026-10-03-完整迁移实施记录.md']
errors=[]; links=[]; tables=[]
for f in docs:
    content=f.read_text(encoding='utf-8-sig')
    for label,raw in re.findall(r'\[([^\]\n]*)\]\(([^)\n]*)\)',content):
        raw=raw.strip('<>'); target=unquote(raw.split('#',1)[0])
        if not target or re.match(r'^\w+://',target):continue
        resolved=(f.parent/target).resolve()
        if not resolved.exists():errors.append({'kind':'missingLink','doc':str(f.relative_to(ROOT)),'target':raw})
        links.append({'doc':str(f.relative_to(ROOT)),'target':raw,'exists':resolved.exists()})
    expected=None
    for line_no,line in enumerate(content.splitlines(),1):
        if line.startswith('|'):
            count=len(re.findall(r'(?<!\\)\|',line))-1
            if expected is None:expected=count
            elif expected!=count:errors.append({'kind':'tableColumns','doc':str(f.relative_to(ROOT)),'line':line_no,'expected':expected,'actual':count})
            tables.append((str(f.relative_to(ROOT)),line_no,count))
        else:expected=None

doc=docs[0].read_text(encoding='utf-8')
groups=[int(n) for n in re.findall(r'^\| (\d+)\. ',doc.split('## 2.')[0],re.M)]
if groups!=list(range(1,33)):errors.append({'kind':'featureGroups','actual':groups})
tool_section=doc.split('## 2. 全部内置工具')[1].split('## 3.')[0]
tool_names=re.findall(r'^\| `([a-z_]+)\(',tool_section,re.M)
if len(tool_names)!=18 or len(set(tool_names))!=18:errors.append({'kind':'tools','actual':tool_names})
classes={p.stem for p in (ROOT/'ruoyi-backend/ruoyi-paicli').glob('**/src/main/java/**/*.java')}
missing_classes=sorted(set(re.findall(r'\bPc[A-Z][A-Za-z]+',doc))-classes)
if missing_classes:errors.append({'kind':'classReferences','missing':missing_classes})
baseline=json.loads((OUT/'审查源码基线.json').read_text(encoding='utf-8-sig'))
drift=[]
for entry in baseline['files']:
    p=ROOT/entry['path']
    if not p.exists() or hashlib.sha256(p.read_bytes()).hexdigest()!=entry['sha256']:drift.append(entry['path'])
if drift:errors.append({'kind':'productSourceDrift','paths':drift})
evidence=[]
for name in ['执行核心核对.json','前后端通道核对.json','扩展与评测核对.json','包与入口清单.json','文档独立复核.json']:
    p=OUT/name;d=json.loads(p.read_text(encoding='utf-8-sig'))
    evidence.append({'file':name,'sha256':hashlib.sha256(p.read_bytes()).hexdigest(),'parse':'ok'})
commands=json.loads((OUT/'前后端通道核对.json').read_text(encoding='utf-8-sig'))['command_matrix']
if len(commands)!=51:errors.append({'kind':'commandCount','actual':len(commands)})
result={'date':'2026-12-06','scope':'代码核对文档覆盖、路径/表格、证据可解析与审查期间生产源码稳定；不代表业务验收',
 'featureGroups':len(groups),'builtinTools':len(tool_names),'nativeCommandTypes':len(commands),
 'documentLocalLinks':len(links),'tableRows':len(tables),'productionBaselineFiles':len(baseline['files']),
 'productionSourceDrift':drift,'evidence':evidence,'errors':errors,
 'independentReview':'通道审查者复核正文，4项文案/定位/表格问题已修正；未开展业务验收或产品修复',
 'documents':[{'path':str(p.relative_to(ROOT)).replace('\\','/'),'sha256':hashlib.sha256(p.read_bytes()).hexdigest()} for p in docs]}
(OUT/'文档与证据检查.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(result,ensure_ascii=False,indent=2))
raise SystemExit(1 if errors else 0)
