from pathlib import Path
import json,hashlib,re,xml.etree.ElementTree as ET,zipfile
OUT=Path(__file__).resolve().parent
ROOT=OUT.parents[4]
BASE=ROOT/'ruoyi-backend/ruoyi-paicli'
errors=[]; cases={};runs=[]
baseline=json.loads((OUT/'九项修复-中心全回归逐例.json').read_text(encoding='utf-8-sig'))
for c in baseline['cases']:cases[(c['module'],c['class'],c['name'])]=c
runs.append({'log':'九项修复-中心全回归与候选.log','role':'整套212项基线；保留原1项失败，其余沿用；该项按真实Spring事务定向复验后覆盖','casesSnapshot':'九项修复-中心全回归逐例.json'})
for name in ['九项修复-原生回归与候选.log','九项修复-Skill真实事务契约复验.log','九项修复-CLI定向复验与候选.log']:
    p=OUT/name
    if not p.exists(): errors.append('缺少日志 '+name);continue
    log=p.read_text(encoding='utf-8-sig',errors='replace')
    retained=name=='九项修复-原生回归与候选.log'
    if not retained and ('BUILD SUCCESS' not in log or 'BUILD FAILURE' in log):errors.append('未完成成功运行 '+name)
    classes=list(dict.fromkeys(re.findall(r'Running ([\w.$]+)',log)))
    for klass in classes:
        reports=list(BASE.glob('*/target/surefire-reports/TEST-'+klass+'.xml'))
        if len(reports)!=1:errors.append('报告定位不唯一 '+klass);continue
        report=reports[0];module=report.parents[2].name;r=ET.parse(report).getroot()
        if report.stat().st_mtime<p.stat().st_ctime:errors.append('沿用旧报告 '+klass)
        for c in r.findall('testcase'):
            issue=c.find('failure');issue=issue if issue is not None else c.find('error')
            state='failed' if issue is not None else 'skipped' if c.find('skipped') is not None else 'passed'
            entry={'module':module,'class':c.get('classname'),'name':c.get('name'),'status':state,'log':name}
            if c.find('skipped') is not None:entry['reason']=c.find('skipped').attrib.get('message',c.find('skipped').text or '')
            if issue is not None:entry['issue']=issue.attrib;errors.append('失败 '+klass+'.'+c.get('name'))
            cases[(module,c.get('classname'),c.get('name'))]=entry
    runs.append({'log':name,'sha256':hashlib.sha256(p.read_bytes()).hexdigest(),'classes':classes,'retainedUnaffectedCoreAndRunnerTests':retained})
for c in cases.values():
    if c['status']=='failed':errors.append('最终未关闭用例 '+c['class']+'.'+c['name'])

artifacts=[]
packLog=OUT/'九项修复-示例隔离最终候选.log'
if not packLog.exists() or 'BUILD SUCCESS' not in packLog.read_text(encoding='utf-8-sig',errors='replace'):errors.append('最终示例隔离候选未完成')
for module in ['paicli-api','paicli-cli','paicli-eval']:
    jars=list((BASE/module/'target').glob(module+'-3.9.2.jar'))
    if len(jars)!=1:errors.append('候选JAR不唯一 '+module);continue
    p=jars[0];expected={}
    modules=[module] if module=='paicli-api' else ['paicli-core','paicli-eval'] if module=='paicli-eval' else ['paicli-core','paicli-runner','paicli-cli']
    for current in modules:
        classes=BASE/current/'target/classes'
        for f in classes.glob('com/paicli/**/*.class'):expected[f.relative_to(classes).as_posix()]=hashlib.sha256(f.read_bytes()).hexdigest()
        for f in classes.glob('com/ruoyi/paicli/**/*.class'):expected[f.relative_to(classes).as_posix()]=hashlib.sha256(f.read_bytes()).hexdigest()
    with zipfile.ZipFile(p) as z:
        if any(n.startswith('com/example/') for n in z.namelist()):errors.append('候选包夹带示例 '+module)
        for path,sha in expected.items():
            if path not in z.namelist() or hashlib.sha256(z.read(path)).hexdigest()!=sha:errors.append('候选字节不匹配 '+module+':'+path)
        parser=[n for n in z.namelist() if n.startswith('com/paicli/') and n.endswith('.class')]
        if module=='paicli-api' and set(parser)!={'com/paicli/skill/SkillFrontmatterParser.class','com/paicli/skill/SkillFrontmatterParser$ParseResult.class'}:errors.append('中心运行包混入原生实现 '+str(parser))
    artifacts.append({'module':module,'path':str(p.relative_to(ROOT)).replace('\\','/'),'sha256':hashlib.sha256(p.read_bytes()).hexdigest(),'ownClassBytecodeMatches':len(expected)})

source=BASE/'paicli-core/src/main/java/com/paicli/skill/SkillFrontmatterParser.java'
generated=BASE/'paicli-api/target/generated-sources/skill-contract/com/paicli/skill/SkillFrontmatterParser.java'
parserMatch=generated.exists() and source.read_bytes()==generated.read_bytes()
if not parserMatch:errors.append('共用解析源码不一致或未生成')
entryChecks=json.loads((OUT/'九项修复-候选入口检查.json').read_text(encoding='utf-8-sig'))
if not all(item['passed'] for item in entryChecks['checks']):errors.append('候选入口检查未通过')
cliArtifact=next((item for item in artifacts if item['module']=='paicli-cli'),None)
if cliArtifact and entryChecks['jarSha256']!=cliArtifact['sha256']:errors.append('入口检查不是当前CLI候选')
contractLog=OUT/'九项修复-契约最终复验.log'
if not contractLog.exists() or '"referencesValid": true' not in contractLog.read_text(encoding='utf-8-sig',errors='replace'):errors.append('契约检查未成功')

frontSuite=OUT/'九项修复-前端回归.log';formSuite=OUT/'九项修复-Skill表单单线程复验.log';typeLog=OUT/'九项修复-前端最终类型.log'
for p,needle in [(frontSuite,'229 passed'),(formSuite,'6 passed')]:
    if not p.exists() or needle not in p.read_text(encoding='utf-8-sig',errors='replace'):errors.append('前端测试未完成 '+p.name)
if not typeLog.exists() or re.search(r'error TS\d+',typeLog.read_text(encoding='utf-8-sig',errors='replace')):errors.append('前端类型检查失败或缺失')
browser=json.loads((OUT/'九项修复-Skill浏览器检查.json').read_text(encoding='utf-8-sig'))
if len(browser['passed'])!=6 or browser['pageErrors']:errors.append('组件浏览器检查未完成')
for item in browser['sources']:
    p=ROOT/'frontend/admin-web'/item['file']
    if hashlib.sha256(p.read_bytes()).hexdigest()!=item['sha256']:errors.append('浏览器检查源码漂移 '+item['file'])
byModule={}
for c in cases.values():
    counts=byModule.setdefault(c['module'],{'passed':0,'failed':0,'skipped':0});counts[c['status']]+=1
docFiles=[ROOT/'文档/项目/PaiCLI智能编码项目'/p for p in ['设计附录/原功能与目标对应表.md','完整迁移设计.md','页面使用说明.md','逐模块核对入口.md','开发记录/2026-10-03-完整迁移实施记录.md']]
links=0
for f in docFiles:
    text=f.read_text(encoding='utf-8-sig')
    for raw in re.findall(r'\]\(([^)\n]+)\)',text):
        target=raw.strip('<>').split('#')[0]
        if not target or re.match(r'^\w+://',target):continue
        links+=1
        resolved=(f.parent/target).resolve()
        if resolved==OUT/'九项修复-最终核对.json':continue
        if not resolved.exists():errors.append('文档链接缺失 '+str(f.name)+':'+raw)
sourceFiles=[]
old=json.loads((OUT/'审查源码基线.json').read_text(encoding='utf-8-sig'))['files']
for entry in old:
    p=ROOT/entry['path'];sha=hashlib.sha256(p.read_bytes()).hexdigest()
    if sha!=entry['sha256']:sourceFiles.append({'path':entry['path'],'sha256':sha,'auditBaselineSha256':entry['sha256']})
for p in [BASE/'paicli-core/src/main/java/com/paicli/memory/EmptyReadOnlyMemoryStore.java',BASE/'paicli-core/pom.xml',BASE/'paicli-api/pom.xml',ROOT/'frontend/admin-web/src/views/paicli/components/SkillRegistration.vue',ROOT/'contracts/paicli/runner-v1.openapi.yaml',ROOT/'contracts/paicli/verify-contracts.py']:
    sourceFiles.append({'path':str(p.relative_to(ROOT)).replace('\\','/'),'sha256':hashlib.sha256(p.read_bytes()).hexdigest()})
result={'date':'2026-12-06','scope':'九项修复及关联契约缺陷，沿原五模块与Phase 0–7；非生产业务验收/发布','status':'通过' if not errors else '待完成',
 'javaTests':{'byModule':byModule,'unique':len(cases),'cases':list(cases.values()),'runs':runs},'artifacts':artifacts,'sharedParserSourceMatches':parserMatch,
 'frontend':{'fullSuite':'九项修复-前端回归.log','fullSuitePassed':229,'finalFormSuite':'九项修复-Skill表单单线程复验.log','finalFormPassed':6,'note':'后补名称禁用保护用例后定向复验表单；运行次数不累加','typecheck':'九项修复-前端最终类型.log','browserEvidence':'九项修复-Skill浏览器检查.json'},
 'independentReviews':['九项修复-独立复核.json','九项修复-网页与容量独立复核.json'],
 'documentationReview':'九项修复-文档独立复核.json','entryChecks':'九项修复-候选入口检查.json','contractChecks':'九项修复-契约最终复验.log',
 'packaging':'九项修复-示例隔离最终候选.log','sampleSourcePolicy':'上游com.example.Demo源码保留，运行JAR排除示例包；无Java业务源码变化，已通过回归沿用，重新验证包成员/字节与入口',
 'currentPackageInventory':{'path':'包与入口清单.json','sha256':hashlib.sha256((OUT/'包与入口清单.json').read_bytes()).hexdigest()},
 'originalFailures':['九项修复-中心与执行契约.log','九项修复-中心真实契约复验.log','九项修复-中心首轮逐例.json','九项修复-失败契约定向复验.log'],
 'productionChangedSinceAudit':sourceFiles,'documentLocalLinks':links,'documents':[{'path':str(p.relative_to(ROOT)).replace('\\','/'),'sha256':hashlib.sha256(p.read_bytes()).hexdigest()} for p in docFiles],
 'limits':['实际模型/外部供应商/MCP/CDP/iLink/真实MySQL与Redis未作本次业务运行','本地入口完整装配仍未开放，未切换安装或运行通道','未执行Git写操作'],'errors':errors}
(OUT/'九项修复-最终核对.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps({k:v for k,v in result.items() if k in ['status','artifacts','sharedParserSourceMatches','documentLocalLinks','errors']}|{'javaTests':byModule,'unique':len(cases)},ensure_ascii=False,indent=2))
raise SystemExit(1 if errors else 0)
