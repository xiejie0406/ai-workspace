"""只读核对全量来源与目标，生成本轮覆盖证据；不运行产品或改写来源。"""
import hashlib
import json
from pathlib import Path

root = Path(__file__).resolve().parents[5]
evidence = Path(__file__).resolve().parent
survey = json.loads((evidence.parent / '2026-12-06-双模式重构调研/源码基线与差异清单.json').read_text(encoding='utf-8'))
old = {entry['source']: entry for entry in json.loads((root / 'ruoyi-backend/ruoyi-paicli/paicli-core/source-migration-manifest.json').read_text(encoding='utf-8'))}
owned = {'cli', 'config', 'harness', 'image', 'llm', 'policy', 'render', 'tool', 'tui', 'wechat'}
reasons = {
    'cli/Main.java': '合并MCP/Skill信任、恢复命令、索引与检索新版调用；保留显式runtime分派和联机取消。完整本地公开入口仍关闭，不以源码迁入代替装配验收。',
    'llm/AbstractOpenAiCompatibleClient.java': '合并流式JSON请求与轮次提醒；保留托管凭据、不跟随重定向、中心预算和自研协议校验。',
    'llm/LlmClient.java': 'TurnReminder与自研responseItems同时保留；旧构造兼容，媒体转换保留提醒。',
    'llm/LlmClientFactory.java': '合并供应商别名；保留现有精确型号、受控HTTP、独立Chat/Responses与托管凭据装配。',
    'llm/LlmRetryPolicy.java': '已有singleAttempt与新版语义等价，保留既有受控调用实现。',
    'llm/Sub2ApiClient.java': '由目标Sub2ApiChatClient、Sub2ApiResponsesClient及配套Codec/Endpoint替代；保留完整自研协议，不复制仅地址代理实现。',
    'policy/AuditLog.java': '合并浏览器自动批准审计字段；保留strict写入/force/失败关闭、脱敏和执行前意图记录。',
    'tool/ToolRegistry.java': '合并参数校验、流式文件读取、分页检索、Skill附属文件与写回、PageFetcher；保留中心配置/结果保全/目录/沙箱/调用编号hooks。',
    'tool/ToolArgumentValidator.java': '迁入新版后按已批准安全边界收紧MCP不可验证Schema与JSON尾随/重复键；内置标量兼容保留。',
}

def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()

def destinations(entry):
    if 'source' in entry:
        return entry.get('targets') or entry['disposition']['proposedTargets']
    route = entry['candidateRouting']
    return [route['proposedTarget']] if route.get('proposedTarget') else route.get('candidates', [])

rows = []
own_rows = []
for entry in survey['javaFiles'] + survey['sourceResourcesTestsAndBuildFiles']:
    source = entry.get('source', entry.get('path'))
    expected = entry.get('sourceSha256', entry.get('sha256'))
    paths = destinations(entry)
    # 原同路径缺失的简化Sub2API类有明确的自研替代，不要求复制同名实现。
    if source.endswith('/llm/Sub2ApiClient.java'):
        paths = ['ruoyi-backend/ruoyi-paicli/paicli-core/src/main/java/com/paicli/llm/Sub2ApiChatClient.java',
                 'ruoyi-backend/ruoyi-paicli/paicli-core/src/main/java/com/paicli/llm/Sub2ApiResponsesClient.java']
    row = {'source': source, 'sourceSha256': sha(root/source),
           'sourceMatchesSurvey': sha(root/source) == expected,
           'previousSourceSha256': old.get(source, {}).get('sourceSha256'),
           'targets': [{'path': path, 'exists': (root/path).is_file(),
                        'sha256': sha(root/path) if (root/path).is_file() else None} for path in paths]}
    if source.endswith('/pom.xml'):
        row['disposition'] = '原单工程POM按五模块聚合拆分；原生Jackson2.18.3/schema-validator1.5.9，中心仍继承若依Boot4；不原样覆盖共享依赖。'
    elif source.endswith('/AGENTS.md'):
        row['disposition'] = '只读来源协作说明，保留在参考项目；目标采用工作区既有协作规范，不导入参考仓库授权。'
    elif not paths:
        row['disposition'] = '资料/构建归属需核查'
    rows.append(row)
    suffix = source.split('com/paicli/')[-1]
    if suffix.split('/')[0] in owned and '/paicli-eval/' not in str(paths):
        row = dict(row)
        row['disposition'] = reasons.get(suffix) or ('旧来源未变，保留目标既有若依/平台/安全适配。' if row['previousSourceSha256'] == expected
                                                   else '新版实现及测试已迁入；目标扩展逐差异保留。')
        own_rows.append(row)

missing = [row['source'] for row in rows if row['targets'] and not all(target['exists'] for target in row['targets'])]
source_changed = [row['source'] for row in rows if not row['sourceMatchesSurvey']]
report = {'scope': '源码/测试/资源/构建映射，不代表业务验收或运行版切换',
          'sourceCount': len(rows), 'productionJavaCount': len(survey['javaFiles']),
          'resourcesTestsBuildCount': len(survey['sourceResourcesTestsAndBuildFiles']),
          'missingTargets': missing, 'sourceChangedSinceSurvey': source_changed,
          'entries': rows}
outer_path = evidence/'全量迁移-外围代码核对.json'
if outer_path.exists():
    outer = json.loads(outer_path.read_text(encoding='utf-8'))
    external = []
    seen = {row['source'] for row in rows}
    for entry in outer.get('records', []):
        source = entry.get('source')
        if not source or source in seen:
            continue
        seen.add(source)
        paths = [entry['target']] if isinstance(entry.get('target'), str) else entry.get('targets', [])
        row = {'source': source, 'sourceSha256': sha(root/source),
               'disposition': entry.get('disposition'),
               'sourceMatchesSurvey': entry.get('sourceSha256') in (None, sha(root/source)),
               'targets': [{'path': path, 'exists': (root/path).is_file(),
                            'sha256': sha(root/path) if (root/path).is_file() else None} for path in paths]}
        external.append(row)
        if not row['sourceMatchesSurvey']: source_changed.append(source)
        if row['targets'] and not all(target['exists'] for target in row['targets']): missing.append(source)
    report['additionalSourceCount'] = len(external)
    report['uniqueSourceCount'] = len(seen)
    report['additionalEntries'] = external
    report['distributionAdaptations'] = outer.get('distributionAdaptations', [])
    report['peripheralRuntimePathReview'] = outer.get('runtimePathReview', {})
(evidence/'全量迁移-来源与目标核对.json').write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding='utf-8')
(evidence/'全量迁移-入口工具与模型.json').write_text(json.dumps({'scope': '主对话负责的逐来源处置', 'entries': own_rows}, ensure_ascii=False, indent=2), encoding='utf-8')
print(json.dumps({key: value for key,value in report.items() if key not in ('entries','additionalEntries','distributionAdaptations','peripheralRuntimePathReview')}, ensure_ascii=False))
raise SystemExit(bool(missing or source_changed))
