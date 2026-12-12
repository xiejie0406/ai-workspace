"""保存本轮逐类去注释差异审阅决定；不是自动推断功能等价。"""
from collections import Counter
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
E = ROOT / "文档/项目/KnowFlow企业智能体项目/证据"

# 每项来自实际阅读两份来源去注释后的unified diff；不是方法数量比较。
JAVA = {
    "YuAiAgentApplication": ("独立Boot入口排除DataSourceAutoConfiguration", "恢复Boot数据源并启用Scheduling", "平台替代", "不迁第二个Boot入口或全局调度开关；若依主入口持有装配，模块扫描及后台任务单独开关"),
    "MyLoggerAdvisor": ("记录完整响应，调用后观察", "响应截断到500字符并增加同步耗时日志", "保留用户增强", "请求/响应处理链保留，使用用户截断及耗时实现，避免回退整段响应日志"),
    "ReReadingAdvisor": ("在方法内拼接重复阅读模板并保存原query", "模板提为常量，处理流程及context键保留", "保留用户实现", "模板与前后调用契约相同，常量提取不需要复制第二个Advisor"),
    "BaseAgent": ("达到maxSteps即追加终止提示；初始发送失败后可继续", "只在未FINISHED时追加步数终止，初始SSE发送失败立即return，新增onError清理及具名日志", "保留用户增强", "保留同步/流式循环、清理及最大步数行为；不回退用户终态修正。迁移另补平台身份传播"),
    "ReActAgent": ("think/act调度，异常printStackTrace", "保留调度并改为具名结构化日志", "保留用户增强", "不改变think返回false分支与act执行顺序"),
    "ToolCallAgent": ("同一工具调用管理器，按doTerminate响应名终止", "分组输出工具计划/结果，补异常堆栈，调度与终止名判定相同", "保留用户增强", "保留消息历史、工具执行和终止判断；日志整理不需要回退。terminate别名的终态语义留后续逻辑核对"),
    "YuManus": ("构造器内定义两段提示词，最大20步", "提示词提为静态常量，名称/模型/最大步数相同", "保留用户实现", "同一Agent职责与工具回调输入，无新增最新版业务分支缺失"),
    "AgentState": ("四个枚举值，末项无分号", "四个枚举值，末项增加分号", "保留用户实现", "语法等价，无状态枚举丢失"),
    "LoveApp": ("基础聊天不强制向量；显式RAG用本地loveAppVectorStore", "基础同步/流式及RAG接入PGVector，向量注入改可选", "合并基础聊天与用户PG增强", "保留用户PG主线，但PG关闭时应走最新版基础聊天；本地RAG保留可选接入，显式RAG未配置应明确拒绝，不能new Advisor(null)"),
    "FileBasedChatMemory": ("Kryo文件记忆读写", "增加@Slf4j与说明，读写算法保留", "保留用户实现", "序列化、对话历史增删功能保留；平台用户键隔离单独适配"),
    "CorsConfig": ("全局任意origin+credentials并暴露全部响应头", "origin可配置，补PATCH/maxAge，只暴露文件与请求ID头", "平台替代", "两套全局CORS都不应覆盖若依；来源保全，实际请求复用若依安全配置"),
    "FileConstant": ("接口内定义user.dir/tmp", "改final工具类，Paths跨平台路径，增加目录/扩展名/大小辅助校验", "保留用户增强", "保留原保存根语义和新增辅助API，工具执行时另受平台权限限制"),
    "AiController": ("原始聊天与Manus端点，参数未显式校验", "保留全部端点，补RequestParam/非空校验/会话默认ID/SSE类型与回调/截断日志", "保留用户增强并适配平台", "保留各流式方式和用户输入检查，统一/knowflow前缀及权限，内部聊天key绑定平台用户"),
    "HealthController": ("GET health返回ok字符串", "同一路径返回JVM/内存/uptime，增加liveness/readiness", "保留用户增强", "旧健康意图由扩展健康实现覆盖；模块接口放/knowflow下，平台健康不被替换"),
    "HttpAiInvoke": ("直接POST并输出整个返回", "固定endpoint/30秒超时，识别API错误并提取回复", "保留用户增强", "保留HTTP调用示例，手工入口不在启动时执行，凭据外置"),
    "LangChainAiInvoke": ("模型chat并打印结果", "同模型调用增加try/catch和明确错误输出", "保留用户增强", "LangChain4j示例不丢失，禁止迁入后自动运行"),
    "SdkAiInvoke": ("DashScope SDK调用，统一异常处理，main结束System.exit(0)", "模型常量化，输出正文/token，区分缺key/缺输入/API错误，移除强制退出", "保留用户增强", "原SDK业务调用保留，不将旧System.exit带入共享平台运行"),
    "SpringAiAiInvoke": ("SpringAI手工CommandLineRunner调用", "补明确错误提示/try-catch，默认组件注释", "保留用户增强", "示例完整保存并编译，不能自动成为Boot启动副作用"),
    "TestApiKey": ("示例字面凭据", "示例/真实字面凭据与说明变化", "凭据外置替代", "只保留脱敏来源与环境变量读取入口，不把任何一侧字面秘密作为功能合并"),
    "LoveAppContextualQueryAugmenterFactory": ("空上下文提示与上下文模板", "可见处理代码保持一致，注释/排版差异", "保留用户实现", "实际去注释diff未见处理分支变化，工厂能力在活跃模块保留"),
    "LoveAppDocumentLoader": ("按document/*.md加载并从文件名取状态", "提取pattern常量，增加null/过短文件名跳过与加载日志", "保留用户增强", "保留Markdown元数据与加载规则，避免回退substring边界保护"),
    "LoveAppRagCloudAdvisorConfig": ("云索引固定为恋爱大师", "云索引改为用户的Ai知识库并增加日志", "保留用户配置语义并外置", "不擅自改回教程云资源；迁移使用模块凭据/明确配置，默认不触发外部检索，真实索引留联机核对"),
    "LoveAppRagCustomAdvisorFactory": ("相似度0.5、topK3、状态过滤", "阈值和topK提为常量，过滤规则相同", "保留用户实现", "不改变检索阈值、数量与过滤语义"),
    "LoveAppVectorStoreConfig": ("注册本地SimpleVectorStore，启动加载文档、增强和向量化", "原方法保留但取消@Configuration，改以PG为主，并加进度日志", "合入为可选本地向量能力", "本地store不可仅停留在永不注册类；要求默认关闭的显式本地配置，禁止启动外调，文档载入沿用受控显式入口"),
    "MyKeywordEnricher": ("模型关键词增强数量5", "关键词数提为常量5", "保留用户实现", "增强数量和模型调用算法相同，不新增重复实现"),
    "MyTokenTextSplitter": ("默认切分及200/100/10/5000/true自定义参数", "保留参数，新增切片数量与平均大小调试日志", "保留用户增强", "切分参数不变，保留用户观测信息，不以日志证明切片质量"),
    "PgVectorVectorStoreConfig": ("配置注释但方法含启动加载文档并vectorStore.add", "按app.rag.pgvector.enabled显式注册，移除启动重复文档添加", "保留用户增强并适配平台", "保留PG/HNSW/余弦/批次语义；初始化schema固定false，JdbcTemplate绑定知识库专用连接，不执行原自动插入"),
    "QueryRewriter": ("每次直接调用QueryTransformer", "增加最多1000项缓存/清理API、失败回退原问题方法", "保留用户增强", "保留原改写入口与新增回退/缓存，不回退成每次重复调用。缓存隔离/淘汰效果属后续逻辑核对"),
    "MultiQueryExpanderDemo": ("多查询扩展示例", "去注释处理代码未见差异", "保留用户实现", "示例方法保留，不以排版差异重复新增类"),
    "FileOperationTool": ("文件名直接拼路径并读写", "文件名拒绝路径分隔/..，读取限制10MB并检查存在", "保留用户增强", "保留读写能力与路径/大小保护，迁移另加共同工具权限入口"),
    "PDFGenerationTool": ("整段内容生成PDF，每次创建中文字体", "校验文件名/补pdf后缀/按换行分段/缓存字体", "保留用户增强", "PDF生成和中文能力保留；字体跨文档复用等原实现细节留后续业务核对，不能说已验证"),
    "ResourceDownloadTool": ("HttpUtil直接下载指定URL", "HTTP协议及内网前缀/文件名检查，连接读取超时，Content-Length上限100MB", "保留用户增强", "不回退无约束下载；DNS/重定向/流式实际大小等残余边界后续核对，工具默认关闭"),
    "TerminalOperationTool": ("Windows cmd执行并等待", "跨平台命令、危险词阻挡、输出上限/等待超时/中断和销毁", "保留用户增强", "保留用户实现，迁移必须增加默认关闭及权限；黑名单不等于已获得任意命令授权，真实工具未执行"),
    "TerminateTool": ("doTerminate()无参返回完成", "doTerminate(reason)可说明终止原因，新增terminate()别名", "保留用户增强", "不丢用户原因反馈及别名；ToolCallAgent对别名的终态判定另列原逻辑核对，不能算已修"),
    "ToolRegistration": ("无条件注册全部工具及终端，key必填", "各工具Bean化，search有key才加入，终端显式开关，新增浏览器工具", "保留用户增强并加平台边界", "保留全部工具实现和按需注册，平台总工具开关默认关闭，执行方法共同校验权限"),
    "WebScrapingTool": ("抓取返回整页HTML", "主入口返回清理后的标题/正文，另提供rawHTML，超时/体积/长度和URL检查", "保留用户增强", "原HTML能力由scrapeWebPageHtml保留，主入口采用用户清理文本行为；网络残余边界不作本轮业务通过"),
    "WebSearchTool": ("搜索后直接subList(0,5)返回JSON", "key/查询校验、15秒超时、错误/空结果处理，安全取min数量，新增1到10条参数及格式化", "保留用户增强", "搜索能力更完整，不能回退少于5条越界行为；模型工具总权限另适配"),
    "ImageSearchTool": ("Pexels图片搜索和取图片URL", "处理代码相同，主要字面凭据不同", "保留实现并外置凭据", "图片搜索配套工程保留，替换硬编码Pexels凭据为环境提供，未执行真实搜索"),
    "YuManusTest": ("原Manus测试用例", "去注释处理代码未见实际变化", "保留测试来源", "测试迁入并保留原意；真实模型/工具型用例不在本轮默认测试中执行"),
}


def main():
    differences = json.loads((E / "source-differences.json").read_text("utf-8"))
    coverage = json.loads((E / "source-active-coverage.json").read_text("utf-8"))
    index = {(r["source"], r["path"]): r for r in coverage["rows"]}
    frontend = json.loads((E / "frontend-mapping.json").read_text("utf-8"))
    front_index = {r.get("source") or r.get("path") or r.get("zipFile"): r for r in frontend.get("latestZipFrontendComparison", [])}
    rows = []
    for item in differences["rows"]:
        name = item["path"]
        stem = Path(name).stem
        row = dict(item)
        active = index.get(("custom", name)) or index.get(("latest", name))
        row["active_target"] = active.get("target") if active else None
        row["active_target_exists"] = active.get("target_exists") if active else None
        if name.endswith(".java") and stem in JAVA:
            latest, custom, decision, rationale = JAVA[stem]
            row.update(latest_behavior=latest, custom_behavior=custom, decision=decision, rationale=rationale, review_method="逐类阅读两份脱敏来源去注释unified diff及相关完整实现；未执行真实业务")
            if stem == "YuAiAgentApplication":
                row["replacement_targets"] = ["ruoyi-backend/ruoyi-admin/src/main/java/com/ruoyi/RuoYiApplication.java", "ruoyi-backend/ruoyi-knowflow/src/main/java/com/ruoyi/knowflow/KnowFlowModuleConfiguration.java"]
            elif stem == "CorsConfig":
                row["replacement_targets"] = ["ruoyi-backend/ruoyi-framework/src/main/java/com/ruoyi/framework/config/ResourcesConfig.java", "ruoyi-backend/ruoyi-framework/src/main/java/com/ruoyi/framework/config/SecurityConfig.java"]
            if stem in {"LoveApp", "LoveAppVectorStoreConfig"}:
                row["migration_followup"] = "基础聊天回退/可选本地RAG已按实际源码复读：无store返回空Advisor，本地store有独立条件开关且Bean不自动加载文档；离线测试与真实业务结论另记"
        elif name.endswith("/OllamaAiInvoke.java"):
            row.update(decision="合入最新版独有源码", rationale="用户版无此类；已补入活跃后端并重定位Spring AI引用，默认不注册启动Runner", review_method="读取完整新增类与活跃文件")
        elif name.startswith("yu-ai-agent-frontend/"):
            comp = front_index.get(name) or front_index.get(name.removeprefix("yu-ai-agent-frontend/"))
            row.update(decision="沿用前端逐文件决定", rationale=comp.get("decision") if comp else "用户Vue主干迁若依，原App/main/router/全局样式由平台对应设施替代；构建描述和来源原文保全", detail_source="frontend-mapping.json#latestZipFrontendComparison")
        elif name.startswith("doc/images/"):
            row.update(decision="保留最新版说明资产", rationale="13张最新版说明图完整保全，不是缺失的运行功能模块")
        elif name.endswith(".java"):
            row.update(decision="保留用户主干源码", rationale="最新版无同路径时保留用户独有实现；双方已有且没有处理变化时沿用主干。具体来源及活跃文件可追溯，不声称业务逻辑已逐项验收")
        elif "application" in name or name.endswith("mcp-servers.json"):
            row.update(decision="保全来源，运行配置由模块显式替代", rationale="不复制字面凭据、原端口/全局数据源、自动SQL和MCP进程命令；平台配置及本模块显式开关持有活跃行为")
            row["replacement_targets"] = ["ruoyi-backend/ruoyi-knowflow/src/main/resources/application-knowflow.yml", "ruoyi-backend/ruoyi-knowflow/src/main/resources/knowflow.properties"]
            if name.endswith("mcp-servers.json"):
                row["replacement_targets"].append("ruoyi-backend/ruoyi-knowflow/src/main/java/com/ruoyi/knowflow/mcp/KnowFlowMcpProvider.java")
        elif name == "pom.xml":
            row.update(decision="若依父工程替代独立平台，保留用户业务依赖", rationale="双方均Boot3.4.4/Java21/SpringAI1.0；用户新增ORM/数据库/解析等依赖保留，活跃模块适配Java17/Boot4及私有AI隔离")
            row["replacement_targets"] = ["ruoyi-backend/ruoyi-knowflow/pom.xml", "ruoyi-backend/ruoyi-knowflow/ai-compat/pom.xml", "ruoyi-backend/pom.xml"]
        else:
            row.update(decision="来源支撑保全", rationale="说明、资源、脚本或独立工程构建输入按来源保留；不另建第二个活跃平台，不执行原部署命令")
        rows.append(row)
    missing = [r["path"] for r in rows if r["path"].endswith(".java") and r.get("java_preserved_tokens_equal") is False and Path(r["path"]).stem not in JAVA]
    if missing:
        raise SystemExit("Missing specific Java review decisions: " + repr(missing))
    supplementary = []
    for item in coverage["rows"]:
        if item["source"] != "supplement":
            continue
        supplementary.append({"sourceRoot": "supplement", "path": item["path"], "source_sha256": item["source_sha256"], "reference": item["reference"], "active_target": item.get("target"), "active_target_exists": item.get("target_exists"), "decision": "独有辅助源码迁入活跃脚本" if item["coverage"] == "active" else "工作区补充说明或历史辅助保全", "rationale": item.get("decision"), "coverage": item["coverage"]})
    report = {"date": "2026-12-06", "scope": "来源差异合并决定；不等同于独立代码审查或业务逻辑逐项验收", "java_non_equal_token_reviews": sum(r["path"].endswith(".java") and r.get("java_preserved_tokens_equal") is False for r in rows), "summary": dict(Counter(r["decision"] for r in rows)), "rows": rows, "supplementary_decisions": supplementary}
    (E / "source-merge-decisions.json").write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({"decisions": len(rows), "specific_java_reviews": report["java_non_equal_token_reviews"]}, ensure_ascii=False))


if __name__ == "__main__":
    main()
