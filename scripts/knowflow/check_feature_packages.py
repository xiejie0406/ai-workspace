"""KnowFlow功能/代码包静态地图：解析实际路由、导入、HTTP调用、Controller与SQL；不执行业务。"""
from __future__ import annotations
import argparse
from collections import Counter
import hashlib
import json
from pathlib import Path
import re
import subprocess

ROOT = Path(__file__).resolve().parents[2]
MAP = ROOT / "文档/项目/KnowFlow企业智能体项目/证据/feature-package-map.json"
JAVA = ROOT / "ruoyi-backend/ruoyi-knowflow/src/main/java"
FRONT = ROOT / "frontend/admin-web/src"
RESOURCES = ROOT / "ruoyi-backend/ruoyi-knowflow/src/main/resources"

NODE = r'''
const fs=require('fs'),path=require('path');const root=process.argv[1];
const parser=require(path.join(root,'frontend/admin-web/node_modules/@babel/parser'));
const sfc=require(path.join(root,'frontend/admin-web/node_modules/@vue/compiler-sfc'));
const absolute=p=>path.join(root,p),rel=p=>path.relative(root,p).replace(/\\/g,'/');
function walk(n,fn,anc=[]){if(!n||typeof n!=='object')return;if(n.type)fn(n,anc);for(const [k,v] of Object.entries(n)){if(['loc','start','end','extra','comments','tokens','errors'].includes(k))continue;if(Array.isArray(v))for(const x of v)walk(x,fn,n.type?[...anc,n]:anc);else if(v&&typeof v==='object')walk(v,fn,n.type?[...anc,n]:anc)}}
function parse(code){return parser.parse(code,{sourceType:'unambiguous',plugins:['typescript'],errorRecovery:true})}
function expr(n,code){if(!n)return '';if(n.type==='StringLiteral')return n.value;if(n.type==='TemplateLiteral')return n.quasis.map((q,i)=>q.value.cooked+(i<n.expressions.length?'${'+code.slice(n.expressions[i].start,n.expressions[i].end)+'}':'')).join('');return code.slice(n.start,n.end)}
function resolve(file,s){let p=s.startsWith('@/')?path.join(root,'frontend/admin-web/src',s.slice(2)):s.startsWith('.')?path.resolve(path.dirname(file),s):null;if(!p)return null;for(const x of [p,p+'.js',p+'.vue',p+'.ts',path.join(p,'index.js')])if(fs.existsSync(x)&&fs.statSync(x).isFile())return rel(x);return rel(p)}
function list(dir){return fs.readdirSync(dir,{withFileTypes:true}).flatMap(e=>e.isDirectory()?list(path.join(dir,e.name)):[path.join(dir,e.name)])}
const routeFile=absolute('frontend/admin-web/src/views/knowflow/routes.js');const routeCode=fs.readFileSync(routeFile,'utf8'),routeAST=parse(routeCode);let sourceRoutes,vars={};
walk(routeAST,n=>{if(n.type==='VariableDeclarator'&&n.id.type==='Identifier'){vars[n.id.name]=n.init;if(n.id.name==='sourceRoutes')sourceRoutes=n.init}});
function value(n){if(!n)return null;if(n.type==='StringLiteral'||n.type==='BooleanLiteral'||n.type==='NumericLiteral')return n.value;if(n.type==='ObjectExpression')return Object.fromEntries(n.properties.filter(p=>p.type==='ObjectProperty').map(p=>[p.key.name||p.key.value,value(p.value)]));if(n.type==='ArrayExpression')return n.elements.map(value);if(n.type==='CallExpression'&&n.callee.name==='erpRoadmap')return value(n.arguments[0]);if(n.type==='Identifier')return n.name;return expr(n,routeCode)}
function component(n){if(!n)return null;if(n.type==='Identifier'&&vars[n.name])n=vars[n.name];let found=null;walk(n,x=>{if(x.type==='CallExpression'&&x.callee.type==='Import'&&x.arguments[0]?.type==='StringLiteral')found=resolve(routeFile,x.arguments[0].value)});return found}
let routeObjects=[...(sourceRoutes?.elements||[])];walk(routeAST,n=>{if(n.type==='CallExpression'&&n.callee.type==='MemberExpression'&&n.callee.object.name==='sourceRoutes'&&n.callee.property.name==='push')routeObjects.push(...n.arguments)});
const routes=[];function route(n,parent=''){if(n?.type!=='ObjectExpression')return;let p=Object.fromEntries(n.properties.filter(p=>p.type==='ObjectProperty').map(p=>[p.key.name||p.key.value,p.value]));const v=value(p.path);if(typeof v!=='string')return;let full=v.startsWith('/')?v:parent.replace(/\/$/,'')+'/'+v;let name=value(p.name);routes.push({path:full,source_name:name,registered_name:name?'Knowflow'+name:null,page:component(p.component),meta:value(p.meta)||{},redirect:p.redirect?expr(p.redirect,routeCode):null,line:n.loc.start.line});if(p.children?.type==='ArrayExpression')p.children.elements.forEach(x=>route(x,full))}routeObjects.forEach(x=>route(x));
routes.push({path:'/knowflow/index',source_name:'若依菜单工作区入口',registered_name:null,page:'frontend/admin-web/src/views/knowflow/index.vue',meta:{title:'KnowFlow企业智能体'},line:1});
const files=[];for(const dir of ['frontend/admin-web/src/views/knowflow','frontend/admin-web/src/components/knowflow','frontend/admin-web/src/api/knowflow'])for(const file of list(absolute(dir))){if(!/\.(vue|js|ts)$/.test(file)||/\.spec\./.test(file))continue;let text=fs.readFileSync(file,'utf8'),code=text,errors=[];if(file.endsWith('.vue')){let v=sfc.parse(text);code=[v.descriptor.script?.content||'',v.descriptor.scriptSetup?.content||''].join('\n');errors=v.errors.map(String)}let ast;try{ast=parse(code);errors.push(...(ast.errors||[]).map(x=>x.message))}catch(e){errors.push(e.message);ast={}}let imports=[],http=[];walk(ast,(n,anc)=>{if(n.type==='ImportDeclaration')imports.push({source:n.source.value,target:resolve(file,n.source.value),names:n.specifiers.map(x=>({local:x.local.name,imported:x.imported?.name||x.imported?.value||(x.type==='ImportDefaultSpecifier'?'default':'*')}))});if(n.type!=='CallExpression')return;let name='',method='';if(n.callee.type==='MemberExpression'&&['get','post','put','patch','delete'].includes(n.callee.property.name)&&['request','api','client'].includes(n.callee.object.name)){name=n.callee.object.name;method=n.callee.property.name.toUpperCase()}else if(n.callee.type==='Identifier'&&['connectSSE','fetch','platformRequest'].includes(n.callee.name)){name=n.callee.name;method=name==='platformRequest'?'UNKNOWN':'GET'}if(!name)return;let arg=n.arguments[0];if(name==='platformRequest'&&arg?.type==='ObjectExpression'){let v=arg.properties.find(x=>(x.key?.name||x.key?.value)==='url');arg=v?.value}if(!arg)return;let url=expr(arg,code);let fn=[...anc].reverse().find(x=>x.type==='FunctionDeclaration'||(x.type==='VariableDeclarator'&&['ArrowFunctionExpression','FunctionExpression'].includes(x.init?.type)));http.push({method,url,function:fn?.id?.name||null,line:n.loc.start.line,transport:name})});files.push({file:rel(file),imports,http_calls:http,parse_errors:errors,mock_imports:imports.filter(x=>/mock/.test(x.target||x.source)).map(x=>x.target||x.source),todo_lines:text.split(/\r?\n/).map((s,i)=>({line:i+1,text:s.trim().slice(0,180)})).filter(x=>/TODO|待实现|暂未实现|占位|演示模式|模拟数据|mock/i.test(x.text)).slice(0,25)})}
process.stdout.write(JSON.stringify({routes,files}));
'''


def clean_java(text):
    pattern = re.compile(r'""".*?"""|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|//[^\r\n]*|/\*.*?\*/', re.S)
    return pattern.sub(lambda m: ''.join('\n' if c=='\n' else ' ' for c in m.group()) if m.group().startswith(('//','/*')) else m.group(), text)


def bracket(text,start,left='(',right=')'):
    depth=0;quote=None;escape=False
    for i in range(start,len(text)):
        c=text[i]
        if quote:
            if escape:escape=False
            elif c=='\\':escape=True
            elif c==quote:quote=None
            continue
        if c in '\"\'':quote=c;continue
        if c==left:depth+=1
        elif c==right:
            depth-=1
            if depth==0:return i
    raise ValueError('unbalanced Java delimiter')


def annotation_paths(args):
    named=re.search(r'\b(?:value|path)\s*=\s*',args)
    value=args[named.end():].lstrip() if named else args.lstrip()
    if value.startswith('{'):part=value[:bracket(value,0,'{','}')+1]
    else:
        literal=re.match(r'"(?:\\.|[^"\\])*"',value,re.S);part=literal.group() if literal else ''
    return re.findall(r'"((?:\\.|[^"\\])*)"',part) or ['']


def annotations(text):
    found=[]
    for match in re.finditer(r'@(?:[\w.]+\.)?(RequestMapping|GetMapping|PostMapping|PutMapping|DeleteMapping|PatchMapping)\s*(\()?',text):
        end=bracket(text,match.end()-1) if match.group(2) else match.end()
        args=text[match.end():end] if match.group(2) else ''
        found.append({'start':match.start(),'end':end+1,'kind':match.group(1),'args':args,'paths':annotation_paths(args)})
    return found


def java_inventory():
    classes=[];controllers=[]
    for file in sorted(JAVA.rglob('*.java')):
        raw=file.read_text('utf8');text=clean_java(raw);package=re.search(r'\bpackage\s+([\w.]+)\s*;',text)
        if not package:continue
        cls=re.search(r'\b(?:public\s+)?(?:abstract\s+|final\s+)?(class|interface|record|enum)\s+(\w+)',text)
        if not cls:continue
        imports=re.findall(r'\bimport\s+(?:static\s+)?([\w.]+)\s*;',text)
        item={'class':cls.group(2),'package':package.group(1),'qualified_name':package.group(1)+'.'+cls.group(2),'file':file.relative_to(ROOT).as_posix(),'imports':[x for x in imports if x.startswith(('com.yupi.yuaiagent.','com.ruoyi.knowflow.'))],'tables':re.findall(r'@TableName\s*\(\s*"([^"]+)"',text),'sql_tables':sorted(set(re.findall(r'\b(?:from|join|into|update)\s+([a-z_][a-z_0-9]+)',text,re.I))),'role':'mapper' if '@Mapper' in text or 'BaseMapper<' in text else 'entity' if '@TableName' in text else 'service' if re.search(r'@Service\b',text) else 'configuration' if re.search(r'@Configuration\b',text) else cls.group(1),'methods':re.findall(r'\bpublic\s+(?:(?:static|final|synchronized)\s+)*(?:[\w<>?,.\[\]]+\s+)+(\w+)\s*\(',text),'todo_lines':[{'line':i+1,'text':line.strip()[:180]} for i,line in enumerate(raw.splitlines()) if re.search(r'TODO|待实现|暂未实现|mock|占位',line,re.I)][:15]}
        classes.append(item)
        if not re.search(r'^\s*@(?:[\w.]+\.)?(?:RestController|Controller)\b',text[:cls.start()],re.M):continue
        maps=annotations(text);base=next((a['paths'] for a in maps if a['start']<cls.start()),['']);methods=[]
        for annotation in maps:
            if annotation['start']<cls.start():continue
            rest=text[annotation['end']:];method=re.search(r'\bpublic\s+(?:(?:static|final|synchronized)\s+)*(?:[\w<>?,.\[\]]+\s+)+(\w+)\s*\(',rest)
            if not method:continue
            begin=annotation['end']+method.start();body_start=text.find('{',annotation['end']+method.end());body_end=bracket(text,body_start,'{','}') if body_start>=0 else len(text);body=text[body_start:body_end]
            http=annotation['kind'].removesuffix('Mapping').upper();http='ANY' if http=='REQUEST' else http
            if http=='ANY':
                named=re.findall(r'RequestMethod\.(\w+)',annotation['args']);http='|'.join(named) or 'ANY'
            summaries=re.findall(r'@Operation\s*\(\s*summary\s*=\s*"([^"]+)"',text[max(cls.end(),annotation['start']-500):annotation['start']]);summary=summaries[-1] if summaries else None
            for prefix in base:
                for path in annotation['paths']:
                    url=(prefix.rstrip('/')+'/'+path.lstrip('/')).rstrip('/') or '/'
                    methods.append({'http_method':http,'url':url,'java_method':method.group(1),'line':text.count('\n',0,begin)+1,'summary':summary,'calls':sorted(set(re.findall(r'\b([a-z]\w*)\.([a-z]\w*)\s*\(',body)))})
        dependencies=re.findall(r'private\s+(?:final\s+)?([A-Z]\w*(?:<[^;]+>)?)\s+(\w+)\s*;',text)
        conditions=re.findall(r'@ConditionalOn(?:Property|Bean)[^\n]*',text[:cls.start()])
        controllers.append({**item,'base_paths':base,'conditional_annotations':conditions,'handler_method_count':len({m['java_method'] for m in methods}),'dependencies':[{'type':t,'field':n} for t,n in dependencies],'endpoints':methods})
    resources=[]
    for file in sorted(RESOURCES.rglob('*.sql')):
        text=file.read_text('utf8');created=re.findall(r'create\s+table\s+(?:if\s+not\s+exists\s+)?[`"]?([\w.]+)',text,re.I);altered=re.findall(r'alter\s+table\s+[`"]?([\w.]+)',text,re.I);resources.append({'file':file.relative_to(ROOT).as_posix(),'created_tables':created,'altered_tables':altered,'tables':sorted(set(created+altered))})
    return classes,controllers,resources


def normalized_url(url):
    url=url.replace('${API_BASE_URL}','/knowflow')
    url=re.sub(r'\$\{[^}]+}', '{value}',url).split('?',1)[0]
    if not url.startswith('/'):return None
    if not url.startswith('/knowflow'):url='/knowflow'+url
    return url.rstrip('/') or '/'


def endpoint_matches(method,url,endpoint):
    if method not in endpoint['http_method'].split('|') and endpoint['http_method']!='ANY':return False
    pattern=''.join('[^/]+' if part.startswith('{') and part.endswith('}') else re.escape(part) for part in re.split(r'(\{[^}]+})',endpoint['url']))
    return bool(re.fullmatch(pattern,url))


GROUPS = {
 '工作区与概览':{'controllers':['ErpDashboardController','HealthController'],'purpose':'工作区导航、ERP汇总指标与模块健康探针'},
 '知识库与问答运营':{'controllers':['KnowFlowController'],'purpose':'知识库、文档、分段、问答会话、引用、日志和质量任务；不能据页面名推定SOP和报告后端已实现'},
 '商品导入与治理':{'controllers':['ProductAssistantController','ProductGovernanceController'],'purpose':'上传解析、字段映射、导入校验、商品主数据、变更/治理、AI动作和评测'},
 '客户与通用主数据':{'controllers':['CustomerController','MasterDataController'],'purpose':'客户档案及按domain/resource白名单组织的基础资料CRUD'},
 '询报价与销售':{'controllers':['QuoteAssistantController','SalesOrderDraftController'],'purpose':'询价资料解析、商品匹配、报价计算与输出、正式报价与销售订单草稿'},
 '采购':{'controllers':['PurchaseAssistantController'],'purpose':'采购需求/订单、供应商报价、采购建议及收货等原有采购助手处理'},
 '制造资料与排产':{'controllers':['ManufacturingDataController','PlanningController'],'purpose':'BOM/工艺路线等生产资料、订单计划、齐套、排程及执行反馈'},
 '仓库与库存':{'controllers':['WarehouseAssistantController'],'purpose':'库存台账/流水、出入库、调拨盘点及仓库AI动作和异常扫描'},
 '财务':{'controllers':['FinanceAssistantController'],'purpose':'财务工作台、应收应付、账单/流水、核销/对账、审批与操作审计'},
 'AI会话任务与工作台':{'controllers':['ErpAiSessionController','ErpAiChatController','ErpAiTaskCenterController'],'purpose':'跨助手会话、消息、任务中心与各业务动作的编排入口'},
 '桌面比价':{'controllers':['PriceCompareAgentController'],'purpose':'Java受控调用独立Electron比价代理，不把代理作为第二套业务数据库'},
 '原始AI应用与示例':{'controllers':['AiController','LoveAppDemoController','ChatClientDemoController','YuManusDemoController','ToolsDemoController','RagDemoController'],'purpose':'原恋爱对话、Manus智能体、ChatClient/RAG/工具示例和流式入口'},
 '医疗知识与咨询':{'controllers':['MedicalConsultController','MedicalKnowledgeController'],'purpose':'恢复医疗咨询/知识导入与检索、医疗向量及原9类源码；现有TODO如实保留'},
 '资源与前端演示边界':{'controllers':[],'purpose':'资源页、通用占位、SOP/报告/设置等需按实际API或Mock区分的前端能力'},
 '经营与专题报表':{'controllers':[],'purpose':'经营、销售、生产、库存、财务专题报表页；当前页面无API时按本地展示记录，不编造报表服务'},
 '系统配置与权限页':{'controllers':[],'purpose':'编码/导入模板/字典/审批/用户与系统设置；页面样例不等于若依正式权限维护'},
 '生产执行与质量页':{'controllers':[],'purpose':'生产订单/工单/报工/成品入库及独立质量页面；与已有排产、仓库后端区分真实接线'},
}

PAGE_OWNERS = {
 '工作区与概览':'index Home ErpDashboard',
 '知识库与问答运营':'Dashboard KnowledgeBases KnowledgeBaseDetail KnowledgeChat QaLogs Reports SopAssistant',
 '商品导入与治理':'ProductMasterData ProductGovernance',
 '客户与通用主数据':'CustomerMasterData SupplierMasterData',
 '询报价与销售':'RfqInquiries QuoteList SalesOrders SalesOrderDrafts DeliveryTracking',
 '采购':'PurchaseRequests PurchaseOrders PurchaseReceipts PurchaseReconciliation SupplierPrices',
 '制造资料与排产':'ManufacturingMasterData ErpPlanning MaterialReadiness',
 '仓库与库存':'ErpWarehouseAssistant WarehouseLocations AvailableQuantity InboundOrders OutboundOrders InventoryTransactions InventoryAdjustments InventoryCounts TransferOrders',
 '财务':'ErpFinance Receivables Payables Cashflows Invoices Reconciliations CostMargin',
 'AI会话任务与工作台':'AiTaskCenter ErpAiAssistant ERPModuleRoadmap',
 '医疗知识与咨询':'MedicalConsult',
 '原始AI应用与示例':'LoveMaster SuperAgent',
 '经营与专题报表':'BusinessDashboard FinanceReports InventoryReports ProductionReports SalesReports',
 '系统配置与权限页':'CodingRules ImportTemplates ErpDictionaries ErpApprovalRules UsersPermissions Settings',
 '生产执行与质量页':'ProductionOrders WorkOrders OperationReports FinishedGoodsReceipt IncomingInspection ProcessInspection FinishedInspection QualityExceptions LotTraceability',
 '资源与前端演示边界':'BusinessPage PlaceholderPage Resources',
}
PACKAGE_ROOTS = {
 '工作区与概览':['com.yupi.yuaiagent.knowflow.erp.dashboard','com.yupi.yuaiagent.controller'],
 '知识库与问答运营':['com.yupi.yuaiagent.knowflow.controller','com.yupi.yuaiagent.knowflow.service','com.yupi.yuaiagent.knowflow.model','com.yupi.yuaiagent.knowflow.config'],
 '商品导入与治理':['com.yupi.yuaiagent.knowflow.erp.product'],
 '客户与通用主数据':['com.yupi.yuaiagent.knowflow.erp.customer','com.yupi.yuaiagent.knowflow.erp.masterdata'],
 '询报价与销售':['com.yupi.yuaiagent.knowflow.erp.quote'],
 '采购':['com.yupi.yuaiagent.knowflow.erp.purchase'],
 '制造资料与排产':['com.yupi.yuaiagent.knowflow.erp.planning'],
 '仓库与库存':['com.yupi.yuaiagent.knowflow.erp.warehouse'],
 '财务':['com.yupi.yuaiagent.knowflow.erp.finance'],
 'AI会话任务与工作台':['com.yupi.yuaiagent.knowflow.erp.common','com.yupi.yuaiagent.knowflow.erp.chat','com.yupi.yuaiagent.knowflow.erp.aitask'],
 '桌面比价':['com.yupi.yuaiagent.knowflow.erp.pricecompare'],
 '原始AI应用与示例':['com.yupi.yuaiagent.agent','com.yupi.yuaiagent.advisor','com.yupi.yuaiagent.app','com.yupi.yuaiagent.chatmemory','com.yupi.yuaiagent.tools','com.yupi.yuaiagent.rag','com.yupi.yuaiagent.demo','com.yupi.yuaiagent.controller'],
 '医疗知识与咨询':['com.yupi.yuaiagent.medical'],
}


def build():
    front=json.loads(subprocess.check_output(['node','-e',NODE,str(ROOT)],cwd=ROOT,text=True,encoding='utf8'))
    classes,controllers,resources=java_inventory();controller_index={c['class']:c for c in controllers};files={x['file']:x for x in front['files']}
    for group,meta in GROUPS.items():
        for name in meta['controllers']:
            if name not in controller_index:raise ValueError('Expected Controller missing: '+name)
            controller_index[name].setdefault('groups',[]).append(group)
    for entry in front['files']:
        for call in entry['http_calls']:
            variants=[]
            if entry['file'].endswith('/erpFinanceAssistant.js'):
                if '${action}' in call['url'] and '/risks/' in call['url']:
                    actions=sorted({m['url'].rsplit('/',1)[-1] for c in controllers if c['class']=='FinanceAssistantController' for m in c['endpoints'] if m['http_method']=='POST' and re.fullmatch(r'/knowflow/erp/finance/risks/\{[^}]+}/[a-z]+',m['url'])})
                    page=(FRONT/'views/knowflow/pages/ErpFinance.vue').read_text('utf8');observed=sorted(set(re.findall(r"handleFinanceRisk\(\{[^}]*?action:\s*'([^']+)'",page)))
                    variants=[{'selector_value':action,'url':call['url'].replace('${action}',action)} for action in actions]
                    call['finite_dynamic_contract']={'selector':'action','allowed_backend_values':actions,'observed_page_values':observed,'note':'后端只声明这些固定动作；模板并不接受任意action，未知值仍需拒绝或404'}
                elif call['url'].startswith('pathMap[reportType]'):
                    source=(ROOT/entry['file']).read_text('utf8');match=re.search(r'const\s+pathMap\s*=\s*\{(.*?)\}',source,re.S)
                    options=re.findall(r"(\w+)\s*:\s*['\"]([^'\"]+)['\"]",match.group(1) if match else '')
                    variants=[{'selector_value':key,'url':url} for key,url in options]
                    fallback=re.search(r'\|\|\s*pathMap\.(\w+)',call['url'])
                    call['finite_dynamic_contract']={'selector':'reportType','declared_values':[key for key,url in options],'fallback_selector':fallback.group(1) if fallback else None,'note':'从实际pathMap读取；未知reportType按当前代码回退finance_daily，不等于任意报表服务均存在'}
            call['url_variants']=variants
            url=normalized_url(call['url']);call['module_url']=url;matches=[]
            urls=[normalized_url(v['url']) for v in variants] if variants else [url]
            for candidate in urls:
                if not candidate:continue
                for controller in controllers:
                    for endpoint in controller['endpoints']:
                        if endpoint_matches(call['method'],candidate,endpoint):matches.append({'controller':controller['class'],'method':endpoint['java_method'],'url':endpoint['url'],'groups':controller['groups']})
            call['backend_matches']=matches
    pages=[]
    for file,entry in files.items():
        if not file.startswith('frontend/admin-web/src/views/knowflow/') or not file.endswith('.vue'):continue
        visited=set();apis={};components=set();
        def visit_api(name,symbols,seen=None):
            seen=set() if seen is None else seen
            if name in seen:return
            seen.add(name);apis.setdefault(name,set()).update(symbols)
            for imp in files.get(name,{}).get('imports',[]):
                target=imp['target']
                if target and '/api/knowflow/' in target and not target.endswith(('/index.js','/config.js','/stream.js')):
                    visit_api(target,{x['imported'] for x in imp['names']},seen)
        def visit(name):
            if name in visited or name not in files:return
            visited.add(name)
            for imp in files[name]['imports']:
                target=imp['target']
                if not target:continue
                if '/api/knowflow/' in target:
                    visit_api(target,{x['imported'] for x in imp['names']});continue
                if '/components/knowflow/' in target or (target.endswith('.vue') and '/views/knowflow/' in target):
                    components.add(target);visit(target)
        visit(file)
        matched=[]
        for name in visited:
            for call in files[name]['http_calls']:matched+=call.get('backend_matches',[])
        for api,symbols in apis.items():
            for call in files.get(api,{}).get('http_calls',[]):
                if call['function'] in symbols or '*' in symbols or 'default' in symbols:
                    matched+=call.get('backend_matches',[])
        routes=[r for r in front['routes'] if r['page']==file]
        groups=sorted({g for m in matched for g in m['groups']})
        primary=next((g for g,names in PAGE_OWNERS.items() if Path(file).stem in names.split()),None)
        if primary is None:raise ValueError('Page lacks reviewed business owner: '+file)
        pages.append({'file':file,'routes':routes,'api_imports':[{'file':k,'symbols':sorted(v)} for k,v in sorted(apis.items())],'components':sorted(components),'backend_controllers':sorted({m['controller'] for m in matched}),'groups':[primary],'backend_groups':groups,'mock_imports':sorted({m for n in visited for m in files[n].get('mock_imports',[])}),'todo_lines':entry['todo_lines'],'parse_errors':entry['parse_errors'],'binding_status':'已有静态HTTP对应，未做业务联机' if matched else '未见本页业务HTTP对应；按入口/样例/占位或待接线具体说明'})
    known_tables={t for r in resources for t in r['tables']}
    for item in classes:
        content=(ROOT/item['file']).read_text('utf8')
        item['referenced_schema_tables']=sorted((set(item['tables'])|set(item['sql_tables'])|set(re.findall(r'"([a-z][a-z_0-9]+)"',content)))&known_tables)
    for group,meta in GROUPS.items():
        roots=PACKAGE_ROOTS.get(group,[]);owned=[c for c in classes if any(c['package']==r or c['package'].startswith(r+'.') for r in roots)]
        tables={t for c in owned for t in c['referenced_schema_tables']}
        meta.update(java_package_roots=roots,java_packages=sorted({c['package'] for c in owned}),java_files=[c['file'] for c in owned],services=[c['qualified_name'] for c in owned if c['role']=='service'],data_classes=[{'class':c['qualified_name'],'role':c['role'],'tables':c['tables']} for c in owned if c['role'] in ['entity','mapper','record'] or '.model' in c['package']],sql_resources=[r['file'] for r in resources if tables&set(r['tables'])],pages=[p['file'] for p in pages if group in p['groups']],api_files=sorted({a['file'] for p in pages if group in p['groups'] for a in p['api_imports']}))
    static_resources=[p.relative_to(ROOT).as_posix() for directory in [FRONT/'components/knowflow/assets',RESOURCES/'document',RESOURCES/'medical-docs',RESOURCES/'static'] if directory.exists() for p in directory.rglob('*') if p.is_file()]
    companions=[{'group':'桌面壳','root':'frontend/desktop/knowflow-desktop','entries':['electron/main.js','electron/preload.js'],'boundary':'加载批准的若依页面；仅传递运行配置，登录沿用网页'}, {'group':'桌面比价','root':'frontend/desktop/knowflow-price-compare','entries':['src/main.js','src/localServer.js','src/priceCompareService.js'],'boundary':'显式授权的本地HTTP/CDP能力，非主站路由'}, {'group':'图片搜索MCP','root':'ruoyi-backend/knowflow-image-search-mcp','entries':['pom.xml','src/main'],'boundary':'独立MCP服务，不编造若依HTTP业务接口'}, {'group':'历史辅助脚本','root':'scripts/knowflow/legacy','entries':['download_third_category_images.py','erp-quote-image-rpa','jd-anta-white-shoes-import'],'boundary':'仅迁入代码，未执行真实下载、导入或写入'}, {'group':'来源财务E2E','root':'frontend/admin-web/tests/knowflow','entries':['finance-source.spec.js'],'boundary':'保留来源测试，未作为本次业务验收执行'}]
    api_calls=[{'file':f['file'],**call} for f in front['files'] if '/api/knowflow/' in f['file'] for call in f['http_calls'] if call.get('module_url') or call.get('url_variants')]
    unresolved=[{'file':f['file'],**call} for f in front['files'] if '/api/knowflow/' in f['file'] and Path(f['file']).name not in ['index.js','stream.js','config.js'] for call in f['http_calls'] if not call.get('module_url') and not call.get('url_variants')]
    result={'version':1,'date':'2026-12-06','scope':'静态功能与代码包导航，不是业务验收；页面实际导入/HTTP映射、Controller注解/调用、Java包及SQL定义为依据','groups':GROUPS,'pages':pages,'routes':front['routes'],'frontend_files':front['files'],'controllers':controllers,'java_classes':classes,'sql_resources':resources,'static_resources':static_resources,'companions':companions,'api_endpoint_coverage':{'matched':sum(bool(c['backend_matches']) for c in api_calls),'unmatched':[c for c in api_calls if not c['backend_matches']],'unresolved_business_expressions':unresolved,'note':'匹配HTTP方法及路径变量形状，包含别名、泛化资源及有限动态映射；不证明参数、响应、权限或业务规则正确'},'coverage':{'page_files':len(pages),'controllers':len(controllers),'unassigned_controllers':[c['class'] for c in controllers if not c.get('groups')],'parse_errors':[x['file'] for x in front['files'] if x['parse_errors']]}}
    MAP.parent.mkdir(parents=True,exist_ok=True);MAP.write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf8');print(json.dumps(result['coverage'],ensure_ascii=False))


def check():
    data=json.loads(MAP.read_text('utf8'));expected_pages={p.relative_to(ROOT).as_posix() for p in (FRONT/'views/knowflow').rglob('*.vue')};actual_pages=[p['file'] for p in data['pages']]
    expected_controllers={p.relative_to(ROOT).as_posix() for p in JAVA.rglob('*.java') if re.search(r'^\s*@(?:[\w.]+\.)?(?:RestController|Controller)\b',clean_java(p.read_text('utf8')).split('public class ')[0],re.M)};actual_controllers=[c['file'] for c in data['controllers']]
    failures=[]
    if expected_pages!=set(actual_pages):failures.append({'page_coverage_difference':sorted(expected_pages^set(actual_pages))})
    if expected_controllers!=set(actual_controllers):failures.append({'controller_coverage_difference':sorted(expected_controllers^set(actual_controllers))})
    for companion in data.get('companions',[]):
        for entry in companion['entries']:
            if not (ROOT/companion['root']/entry).exists():failures.append({'missing_companion':companion['root']+'/'+entry})
    for collection in ['pages','controllers','java_classes','frontend_files','sql_resources']:
        for item in data[collection]:
            if not (ROOT/item['file']).is_file():failures.append({'missing':item['file']})
    for page in data['pages']:
        if not page.get('groups'):failures.append({'unassigned_page':page['file']})
        for item in page['api_imports']:
            if not (ROOT/item['file']).is_file():failures.append({'missing_api':item['file']})
    for controller in data['controllers']:
        if not controller.get('groups'):failures.append({'unassigned_controller':controller['file']})
    if len(actual_pages)!=len(set(actual_pages)) or len(actual_controllers)!=len(set(actual_controllers)):failures.append({'duplicate_ownership_rows':True})
    for file in data['static_resources']:
        if not (ROOT/file).is_file():failures.append({'missing_resource':file})
    for group,meta in data['groups'].items():
        for key in ['java_files','sql_resources','pages','api_files']:
            for file in meta.get(key,[]):
                if not (ROOT/file).is_file():failures.append({'missing_group_reference':file})
    for page in data['pages']:
        for file in page['components']:
            if not (ROOT/file).is_file():failures.append({'missing_component':file})
    if data['api_endpoint_coverage']['unmatched']:failures.append({'unmatched_api_expressions':len(data['api_endpoint_coverage']['unmatched'])})
    if data['api_endpoint_coverage']['unresolved_business_expressions']:failures.append({'unresolved_api_expressions':len(data['api_endpoint_coverage']['unresolved_business_expressions'])})
    if data['coverage']['parse_errors']:failures.append({'parser_errors':data['coverage']['parse_errors']})
    print(json.dumps({'pages':len(actual_pages),'controllers':len(actual_controllers),'failures':failures},ensure_ascii=False,indent=2));raise SystemExit(1 if failures else 0)


def render():
    data=json.loads(MAP.read_text('utf8'));document=MAP.parent.parent/'功能与代码包对照.md';text=document.read_text('utf8')
    def link(file,label=None):return '['+(label or Path(file).name)+'](../../../'+file+')'
    rows=[]
    for number,(group,metadata) in enumerate(data['groups'].items(),1):
        pages=[p for p in data['pages'] if group in p['groups']]
        if not pages:continue
        rows+=['### '+str(number)+'. '+group,'','| 页面/路由入口 | Vue文件 | 前端API文件 → 实际Controller | 当前源码边界 |','|---|---|---|---|']
        for page in pages:
            title=next((r['meta'].get('title') for r in page['routes'] if r['meta'].get('title')),Path(page['file']).stem)
            urls='<br>'.join('`'+r['path']+'`' for r in page['routes']) or '共用页面壳，不单独注册菜单'
            api='<br>'.join('`'+Path(a['file']).name+'`' for a in page['api_imports']) or '未见业务API导入'
            controllers='、'.join('`'+c+'`' for c in page['backend_controllers']) or '未见本页调用对应Controller'
            stem=Path(page['file']).stem
            if stem in ['index','Home']:boundary='导航入口，不承载正式业务写入'
            elif stem=='BusinessPage':boundary='共用页壳、演示回退开关和警示'
            elif stem=='Resources':boundary='静态资源glob，无业务后端'
            elif stem in ['ERPModuleRoadmap','PlaceholderPage']:boundary='路线图/占位组件，不能算业务已实现'
            elif not page['backend_controllers']:boundary='本地/原型交互；未见本页后端调用'
            else:
                demo=bool(page['mock_imports']) or any('requireDemoMode' in (ROOT/a['file']).read_text('utf8') for a in page['api_imports'])
                boundary='有API，仍含样例或演示回退' if demo else '有静态API对应，业务未验收'
                if any(r['meta'].get('roadmap') or r['meta'].get('placeholder') for r in page['routes']):boundary+='；路由旧注记不作完成判定'
            rows.append('| '+str(title).replace('|','／')+'<br>'+urls+' | '+link(page['file'],page['file'].split('/views/knowflow/')[1])+' | '+api+'<br>→ '+controllers+' | '+boundary+' |')
        rows.append('')
    page_table='\n'.join(rows)
    rows=['| 功能包 | Controller与所在Java包 | 声明入口 | 直接业务依赖 | 处理方法数 / URL映射数 |','|---|---|---|---|---|']
    for controller in data['controllers']:
        package=controller['package'].removeprefix('com.yupi.yuaiagent.')
        deps='、'.join('`'+x['type']+'`' for x in controller['dependencies']) or '直接构造/工具或本类处理，未注入业务Service'
        paths='、'.join('`'+x+'`' for x in controller['base_paths'])
        if controller['class']=='RagDemoController':paths+='；需demo及VectorStore条件'
        rows.append('| '+'、'.join(controller['groups'])+' | '+link(controller['file'],controller['class'])+'<br>`'+package+'` | '+paths+' | '+deps+' | '+str(controller['handler_method_count'])+' / '+str(len(controller['endpoints']))+' |')
    controller_table='\n'.join(rows)
    for name,table in [('PAGE_TABLE',page_table),('CONTROLLER_TABLE',controller_table)]:
        replacement='<!-- '+name+'_START -->\n\n'+table+'\n\n<!-- '+name+'_END -->'
        pattern=r'<!-- '+name+r'_START -->.*?<!-- '+name+r'_END -->'
        if re.search(pattern,text,re.S):text=re.sub(pattern,lambda m:replacement,text,flags=re.S)
        else:text=text.replace('<!-- '+name+' -->',replacement)
    document.write_text(text,encoding='utf8');print(json.dumps({'document':document.relative_to(ROOT).as_posix(),'page_rows':len(data['pages']),'controller_rows':len(data['controllers'])},ensure_ascii=False))


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument('mode',choices=['build','check','render']);args=parser.parse_args();build() if args.mode=='build' else render() if args.mode=='render' else check()
