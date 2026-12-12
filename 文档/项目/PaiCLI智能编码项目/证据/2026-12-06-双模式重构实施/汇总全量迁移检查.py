"""合并定向复验用例和候选摘要，不重复累加，不启动真实业务。"""
import collections
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET
import zipfile

evidence = Path(__file__).resolve().parent
root = Path(__file__).resolve().parents[5]
project = root/'ruoyi-backend/ruoyi-paicli'
baseline = json.loads((evidence/'全量迁移-定向基线逐例.json').read_text(encoding='utf-8'))
cases = {(row['module'],row['class'],row['name']): row for row in baseline['cases']}
final_logs = ['全量迁移-中心失败项复验与候选打包.log', '全量迁移-RunnerCLI最终复验与候选打包.log']
log_results = []

def digest(path): return hashlib.sha256(path.read_bytes()).hexdigest()

for name in final_logs:
    path = project/'target'/name
    text = path.read_text(encoding='utf-8',errors='replace')
    result = {'log':name,'sha256':digest(path),
              'buildSuccess':bool(re.search(r'^\[INFO\] BUILD SUCCESS\s*$',text,re.M))
                             and not re.search(r'^\[INFO\] BUILD FAILURE\s*$',text,re.M)}
    log_results.append(result)
    module = None
    for line in text.splitlines():
        match = re.search(r'--- surefire:[^@]+@ (paicli-[a-z]+) ---',line)
        if match: module=match.group(1)
        match = re.search(r'\[INFO\] Running ([\w.$]+)',line)
        if not match or not module: continue
        suite = match.group(1)
        xml_path = project/module/'target/surefire-reports'/('TEST-'+suite+'.xml')
        for test in ET.parse(xml_path).getroot().findall('testcase'):
            state = next((tag for tag in ['failure','error','skipped'] if test.find(tag) is not None), 'passed')
            state = 'failed' if state == 'failure' else state
            row = {'module':module,'class':test.get('classname',suite),'name':test.get('name'),
                   'status':state,'report':str(xml_path.relative_to(root)),'finalLog':name}
            if state != 'passed':
                row['reason'] = next((test.find(tag).get('message','') for tag in ['failure','error','skipped']
                                      if test.find(tag) is not None),'')[:300]
            cases[(module,row['class'],row['name'])] = row

modules = {}
for module in sorted({row['module'] for row in cases.values()}):
    rows = [row for row in cases.values() if row['module']==module]
    modules[module] = dict(collections.Counter(row['status'] for row in rows))
    modules[module]['tests'] = len(rows)

artifacts = []
definitions = [('paicli-cli', ['paicli-core','paicli-runner','paicli-cli']),
               ('paicli-eval', ['paicli-core','paicli-eval']),('paicli-api',['paicli-api'])]
for module, inputs in definitions:
    path = project/module/'target'/(module+'-3.9.2.jar')
    checked = 0; mismatches=[]
    with zipfile.ZipFile(path) as jar:
        names = set(jar.namelist())
        for origin in inputs:
            classes=project/origin/'target/classes'
            for file in classes.rglob('*.class'):
                name=file.relative_to(classes).as_posix(); checked+=1
                if name not in names or hashlib.sha256(jar.read(name)).hexdigest()!=digest(file):
                    mismatches.append(origin+':'+name)
        resources = {}
        if module == 'paicli-api':
            name='paicli/tools-v1.json'
            resources[name] = hashlib.sha256(jar.read(name)).hexdigest()==digest(project/module/'src/main/resources'/name)
    artifacts.append({'path':str(path.relative_to(root)),'sha256':digest(path),'size':path.stat().st_size,
                      'projectClassesCompared':checked,'mismatches':mismatches,'resources':resources})

entry_checks = []
jar = project/'paicli-cli/target/paicli-cli-3.9.2.jar'
with tempfile.TemporaryDirectory(prefix='migration-entry-',dir=project/'target') as tmp:
    env = {key:value for key,value in os.environ.items() if not key.upper().startswith('PAICLI_')
           and not any(word in key.upper() for word in ['API_KEY','TOKEN','SECRET','PASSWORD','CREDENTIAL'])}
    env.update({'HOME':tmp,'USERPROFILE':tmp})
    checks = [('help',[],0,{}),('center-help',['--runtime','center','--help'],0,{}),
              ('local-closed',['--runtime','local'],3,{}),
              ('legacy-rejected',['runner','--once'],2,{}),
              ('hosted-local-rejected',['--runtime','local'],2,{'PAICLI_WEB_TERMINAL':'true'})]
    for name,args,expected,extra in checks:
        process = subprocess.run([shutil.which('java'),'-Dfile.encoding=UTF-8','-Duser.home='+tmp,'-jar',str(jar),*args],
                                 cwd=tmp,env={**env,**extra},capture_output=True,encoding='utf-8',errors='replace',timeout=60)
        entry_checks.append({'name':name,'exit':process.returncode,'expected':expected,
                             'passed':process.returncode==expected,'stdout':process.stdout,'stderr':process.stderr})

logs = [name for name in (project/'target').glob('全量迁移-*.log')]
for path in logs:
    shutil.copyfile(path,evidence/path.name)

total = dict(collections.Counter(row['status'] for row in cases.values()))
report = {'scope':'全量源码迁移与技术整合；逐例合并，不代表完整功能验收',
          'baseline': '全量迁移-定向基线逐例.json', 'finalRuns':log_results,
          'modules':modules,'total':total,'cases':list(cases.values()),'artifacts':artifacts,
          'entryChecks':entry_checks,
          'mainAssembly':{'passed':False,'reason':'若依全聚合被非本项目ruoyi-mixun缺失BaseEntity等源码类型阻断；未改该项目源码',
                          'log':'全量迁移-若依主服务装配-依赖补齐.log'},
          'frontendTypecheck':{'exit':0,'log':'全量迁移-前端类型检查.log'},
          'businessAcceptanceExecuted':False,'realModelCalled':False,'realDatabaseModified':False,
          'installedRuntimeUpdated':False,'publicLocalEntryEnabled':False}
(evidence/'全量迁移-最终整合核对.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps({'modules':modules,'total':total,'builds':log_results,
                  'artifactMismatches':sum(len(a['mismatches']) for a in artifacts),
                  'entryPassed':all(entry['passed'] for entry in entry_checks)},ensure_ascii=False))
failed = any(row['status'] in ('failed','error') for row in cases.values())
failed |= any(not item['buildSuccess'] for item in log_results)
failed |= any(item['mismatches'] or not all(item['resources'].values()) for item in artifacts)
failed |= any(not item['passed'] for item in entry_checks)
raise SystemExit(bool(failed))
