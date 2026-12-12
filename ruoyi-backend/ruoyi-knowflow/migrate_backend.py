"""一次性迁移辅助：只读取来源；不执行应用或访问业务数据库。"""
from pathlib import Path
import hashlib, json, re, shutil

source = Path(r'D:\编程导航项目\00AI超级智能体\yu-ai-agent')
target = Path(__file__).parent
evidence = target.parents[1] / '文档/项目/KnowFlow企业智能体项目/证据/backend-mapping.json'
replacements = {
    'org.springframework.ai': 'com.ruoyi.knowflow.vendor.springai',
    'com.alibaba.cloud.ai': 'com.ruoyi.knowflow.vendor.alibabaai',
    'io.modelcontextprotocol': 'com.ruoyi.knowflow.vendor.mcp',
    'org.springframework.boot.autoconfigure.jdbc.DataSourceProperties': 'org.springframework.boot.jdbc.autoconfigure.DataSourceProperties',
}
mapping = []
for tree in ('src/main', 'src/test'):
    for src in sorted((source/tree).rglob('*')):
        if not src.is_file(): continue
        relative = src.relative_to(source)
        dst = target/relative
        raw = src.read_bytes()
        item = {'source':str(src), 'sourceSha256':hashlib.sha256(raw).hexdigest(), 'target':str(dst), 'action':'copied'}
        if src.name.startswith('application') and src.suffix in ('.yml','.yaml','.properties') or src.name == 'mcp-servers.json':
            item.update(target=None, action='replaced', reason='由无秘密的knowflow配置及显式运行时配置替代；不复制凭据或外部命令')
        elif src.name in ('YuAiAgentApplication.java', 'CorsConfig.java'):
            item.update(target=None, action='replaced', reason='由若依启动入口、全局CORS和KnowFlowModuleConfiguration替代')
        else:
            dst.parent.mkdir(parents=True,exist_ok=True)
            if src.suffix == '.java':
                content = raw.decode('utf-8-sig')
                for old,new in replacements.items(): content=content.replace(old,new)
                content=re.sub(r'\.getFirst\(\)', '.get(0)', content)
                # 默认禁用来源Schema/回填和种子，保留显式人工执行实现。
                content=re.sub(r'(\$\{[^}\n]*(?:schema-init|legacy-backfill|seed-data-enabled|dev-user-fallback-enabled)):true}', r'\1:false}', content)
                content=content.replace('.initializeSchema(true)', '.initializeSchema(false)')
                # 自有控制器统一模块前缀，并由若依鉴权。
                if re.search(r'@RestController\b',content):
                    marker=re.search(r'@RequestMapping\(([^\n]+)\)',content)
                    if marker:
                        part=marker.group(0)
                        part=re.sub(r'"(/[^"\n]*)"', lambda m:'"'+(m[1] if m[1].startswith('/knowflow') else '/knowflow'+m[1])+'"',part)
                        content=content[:marker.start()]+part+content[marker.end():]
                    content=content.replace('@RestController', '@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi(\'knowflow:access\')")\n@RestController',1)
                dst.write_text(content,encoding='utf-8')
                item['action']='adapted' if content.encode()!=raw else 'copied'
            else:
                shutil.copyfile(src,dst)
        mapping.append(item)
evidence.parent.mkdir(parents=True,exist_ok=True)
evidence.write_text(json.dumps(mapping,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps({'files':len(mapping),'copied':sum(x['action']=='copied' for x in mapping),'adapted':sum(x['action']=='adapted' for x in mapping),'replaced':sum(x['action']=='replaced' for x in mapping)},ensure_ascii=False))
