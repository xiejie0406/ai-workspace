from pathlib import Path
import json, re

ROOT = Path(__file__).resolve().parents[5]
PROJECT = ROOT / '文档/项目/PaiCLI智能编码项目'
OUT = Path(__file__).resolve().parent
DOC = PROJECT / '设计附录/原功能与目标对应表.md'
old = DOC.read_text(encoding='utf-8-sig')
if '版本：2.1' in old:
    raise SystemExit('这是修复前调查的一次性模板；当前正文已原位升级，不允许覆盖。后续直接维护唯一正文，使用汇总九项修复.py核对。')

# 每行保持原32组编号；包是实际代码归属，不为功能虚构独立工程。
rows = [
('ReAct、预算与停滞收尾','agent.Agent / AgentBudget / RunawayGuard','ConversationPane；sessions.ts、tasks.ts','PcSessionService → RunnerEngine → NativeTaskExecutor → Agent；BudgetedLlmClient → LEDGER_MESSAGE/usage → PcRunnerService → MESSAGE/TASK/EVENT → useSession刷新','主干已接；纯文本任务及显式浏览器记忆分别有第4节1、2项阻断。'),
('Plan与依赖图','agent.PlanExecuteAgent；plan.Planner / ExecutionPlan','PlanPanel；tasks.ts','PcSessionController → PcToolService.planAction修订/批准版本 → PLAN/PLAN_STEP → 租约上下文 → NativeTaskExecutor.plan → PlanExecuteAgent → 观察事件 → PcRunnerService更新步骤/结果','修订、依赖和结构化历史已接；未以真实模型执行验证，不能据回调存在认定全流程通过。'),
('产品内部团队','agent.AgentOrchestrator / SubAgent / TeamReviewVerdict','ConversationPane、PlanPanel；tasks.ts','TEAM任务 → NativeTaskExecutor.team → Planner/Worker/Reviewer → 结构化历史、图片、角色模板 → 中心事件与任务终态','迁入新版失败/受阻传播；旧表“Reviewer异常仍完成”不作为当前结论。真实依赖并行、取消恢复待执行核对。'),
('全部内置及动态工具','tool.ToolRegistry / TextEditMatcher / CodeSearchEngine','ExecutionResults、ApprovalDrawer；tasks.ts','Core工具描述 ↔ 中心tool-registry.json → CenterToolRegistry提案 → PcToolService审批/consume → 核心实现 → receipt/artifact → 工具结果显示','18项而非旧17项；save_skill_reference已接中心正式存储。逐工具见第2节。'),
('并行批量、目录互斥与取消','tool.ToolRegistry.executeTools；runtime.Cancellation*','ExecutionResults；tasks.ts','Agent批次 → CenterToolRegistry → DirectoryExecutionLease/PhysicalDirectoryLease → tool执行 → 回执与事件排序；cancel经RunnerLease传播','有线程/跨进程目录锁和令牌绑定，不能用原单进程读写锁代替；真实多Runner竞争及中断续接未验。'),
('人工批准与策略','hitl.*；policy.*','ApprovalDrawer、PendingApprovals、LedgerReader；tasks.ts、audit.ts','PcToolService提案 → APPROVAL/TOOL_CALL → 用户决定 → permit消费 → CenterToolRegistry执行 → TOOL_RECEIPT/SECURITY_AUDIT','中心持有批准与许可；保留硬拒绝、未知字段拒绝，不能以ask/auto或Skill正文绕过。'),
('路径、命令隔离和审计','policy.PathGuard / CommandGuard / AuditLog；tool.CommandSandbox*','个人目录选择、策略/审计；personal.ts、audit.ts','目录身份/指纹 → PathGuard和required隔离 → 消费许可 → Native执行 → PcEvidence/receipt/audit','Windows强隔离、软链/ACL及真实命令进程树仍需平台实测；拒绝执行不等于平台隔离已就绪。'),
('外部不可信结果、URL来源及卸载','tool.ToolResultBoundary / TurnToolPolicy / ToolResultOffloader','LedgerReader、ExecutionResults；files.ts、tasks.ts','工具结果 → untrusted封装/来源校验 → HttpToolResultOffloader → 中心ARTIFACT/消息引用 → 文件/结果读取','中心卸载替代本地权威文件；含凭据的工具输出及大输出实际脱敏/回读未验。'),
('长期记忆与冲突','memory.LongTermMemory / MemoryRetriever / MemoryConflictDetector','knowledge/index.vue内PersonalKnowledgeConfig；knowledge.ts','PcKnowledgeService → MEMORY/MEMORY_VERSION → HttpCentralMemoryStore → MemoryManager → Prompt；/memory和/save经控制任务/许可','主体可追踪；显式浏览器自动写绕过许可适配失败，纯文本读取也冲突。不能标整体闭合。'),
('自动事实和外部污染防护','memory.AutoFactExtractor / ExternalContextTracker / ExplicitMemoryHints','个人知识设置；knowledge.ts','中心开关/用户原话 → NativeTaskExecutor → MemoryManager抽取 → proposeAutomatic → PcRunnerContextService → 待核实记忆','普通自动抽取与显式快捷保存是两条路径；后者有第4节2项确定断点。外部污染后禁自动保存代码仍在。'),
('压缩、Token预算与上下文','memory.MemoryManager / ConversationHistoryCompactor / AutoCompactionManager；context.ContextProfile','ContextPanel、LedgerReader；sessions.ts','PcSessionService context/compact → NativeControlExecutor → 中心ledger/summary → CONTEXT_SUMMARY/MESSAGE → ContextPanel；模型usage回报','有受控压缩和历史回传，但中心自动压缩开关未消费、装配缺累计容量限制，见第4节8、9；摘要失败/预算未知不可伪造0。'),
('代码索引、AST、向量检索与关系图','rag.CodeIndex / CodeAnalyzer / VectorStore / EmbeddingClient','knowledge/index.vue；knowledge.ts；CLI /index /search /graph','PcKnowledgeService登记任务 → NativeControlExecutor.index/search/graph → Runner本地派生SQLite/AST/embedding → INDEX_MANIFEST与事件结果','索引是派生缓存，中心清单为业务状态；模型密钥经托管grant。真实Ollama/远程embedding及检索质量未验。'),
('多供应商协议及图片','llm.*Client / AbstractOpenAiCompatibleClient','模型与设置；connections.ts；ImageAttachments','PcConnectionService provider/model → 租约版本和ManagedProviderGrant → LlmClientFactory / ProfiledLlmClient → BudgetedLlmClient → usage/响应/历史','原8类供应商及自研Sub2API保留；协议代码接通不证明各真实供应商兼容。'),
('模型目录、配置、重试与追踪','llm.ModelCatalog / ModelDiscovery / ModelProfile / LlmRetryPolicy；config.PaiCliConfig','connections/index.vue；connections.ts；CLI /model /config','中心配置/secretRef → PcCommandService或页面更新 → PROVIDER_CONFIG/MODEL_CONFIG → Runner租约能力与有限重试 → 用量账本','中心配置替代本机明文配置权威；网页托管终端拒绝--api-key，要求secret-ref，是明确边界。'),
('网络搜索与网页提取','web.SearchProviderFactory / DeepSeekSearchProvider / WebFetcher / NetworkPolicy','执行结果与模型设置；connections.ts','搜索配置 → NativeControlExecutor.ManagedSearch → web_search → 结构化URL；web_fetch → ToolRegistry.webFetcher → PageFetcher → 结果/审计','普通搜索/HTTP提取有链路；DeepSeek的远程PageFetcher被包装丢失，见第4节4项。'),
('MCP核心及两种传输','mcp.McpServerManager / McpClient；mcp.transport/jsonrpc/protocol/config','connections/index.vue MCP卡片；connections.ts','保存定义/精确hash批准 → PcConnectionService → NativeControlExecutor/McpServerManager → ManagedMcpGrant/Transport → 动态Tool → 中心permit/回执','stdio/StreamableHTTP主体已接；CLI trust漏分派；中心自动恢复策略未接受控重启，见第4节。'),
('MCP资源、提示词、通知和显式引用','mcp.resources / notifications / mention','MCP详情、命令与聊天引用；connections.ts','控制任务列出resources/prompts → CONNECTION_RESULT落MCP_CONFIG → 选择读取/NativeMentionExpander → 引用上下文 → MESSAGE/外部来源标记','资源/提示词和通知失效逻辑可追踪；订阅通知不等于网页持续推流。OAuth/sampling原实现范围不含。'),
('CDP与浏览器会话','browser.BrowserConnector / BrowserSession / BrowserGuard / SensitivePagePolicy','浏览器设置、执行结果；connections.ts','PcConnectionService浏览器定义 → NativeControlExecutor.browserSession → BrowserSession/CDP → 工具操作/敏感动作拒绝 → 中心事件','共享/隔离/指定端口代码可追踪；真实登录态、CDP版本及敏感页面行为未验。'),
('Skills发现、信任、加载与资料','skill.*；tool.LoadedSkillMessages','connections/index.vue Skill查看/启停/重载；connections.ts','中心已批准SKILL_CONFIG → NativeTaskExecutor.approvedSkills复核sha → SkillRegistry → load_skill当轮正文；save_skill_reference → 中心资料写入','正文hash批准存在API，网页未提供注册/批准入口；/skill trust漏分派。不是只靠文件夹存在即生效。'),
('命令行、JLine输入和恢复','cli.Main / CenterCli / CliCommandParser / ResumeCommandHandler','WebTerminalPane为托管入口；terminals.ts','Main --runtime center → CenterCli → ServiceLoader HttpCenterCommandGateway → PcCommandService → 相同session/turn；local见总边界','联机主入口可追踪；/resume及两trust漏接；JLine @路径、补全与按键不能由静态检查证明交互正常。'),
('三种终端渲染器','render.* / render.inline.* / tui.*','WebTerminalPane仅呈现PTY字节，不是第四种Renderer','RendererFactory选择plain/inline/lanterna → CenterCli.render → 终端字节；PTY经RunnerTerminalHost/TerminalChildMain','代码均保留，窗口尺寸、Unicode、焦点/快捷键及真实PTY未实测；本地原生全装配被入口门禁挡住。'),
('写后语法诊断','lsp.LspManager；ToolRegistry写后hook','ExecutionResults、会话消息','write/edit → LspManager JavaParser诊断 → Agent下一轮提醒/工具输出 → 中心LEDGER_MESSAGE/事件 → 页面','原能力是Java语法诊断，不能称为完整LSP服务器；真实修改后展示未验。'),
('快照、恢复、结构化历史与导出','snapshot.*；history.ConversationLedger；tui.history.ConversationSnapshot','SnapshotDialog、SessionHistory、LedgerReader；sessions.ts、knowledge.ts','NativeSnapshotAdapter/SideGit → SNAPSHOT元数据与pre/post；PcKnowledgeService预览/审批 → restore；central ledger → MESSAGE/ARTIFACT → export','中心权威账本替代本地JSONL，快照内容在Runner；/resume原CLI恢复语义未接，不能用网页会话列表替代。'),
('提示词、项目规则及PAI','prompt.*；cli.ProjectMemoryInitializer','个人文件/规则/模板；personal.ts、projectRules.ts、prompts.ts','个人/项目规则与模板版本 → PcRunnerContextService → NativeContextAssembler/PromptAssembler → 角色system prompt；/init受写许可','已有模板/角色透传及PAI读取链；规则冲突优先级和所有真实模型请求内容未动态验证。'),
('后台任务与恢复','cli内runtime.task.*；core.runtime.task.TaskRunner','tasks/index.vue及会话任务；tasks.ts；CLI /task','PcSessionService建TASK → DISPATCH_OUTBOX/TASK_LEASE → RunnerEngine → 回执/对账/终态；旧DurableTaskManager不再作center任务真相','中心替代有意保留；单机SQLite队列在local原生分支受门禁，断电未知副作用不能当安全自动重放。'),
('Runtime API与宿主兼容','runtime.api.*；runner.CenterRuntimeApiServer','无专属Vue页；复用sessions.ts/events.ts后台接口','显式serve → RuntimeLauncher → CenterRuntimeApiServer → 中心gateway → 会话/任务/事件；旧RuntimeApiServer源码保留在CLI','兼容门面走中心，不以保留旧headless直调当联机路径；真实客户端连续会话/流与并发未验。'),
('图片文件、粘贴和能力限制','image.*；llm.ContentPart；cli图片输入','ImageAttachments、ConversationPane；files.ts','上传ARTIFACT/附件 → NativeTaskExecutor校验、处理 → userMessages和历史图片 → 模型vision能力 → 输出/ledger','网页与历史附件链已接；剪贴板属本机CLI能力，local公开入口关闭，不能把上传通过代替剪贴板验证。'),
('微信iLink文本与守护进程','wechat.*；cli.RuntimeLauncher；runner/中心微信控制','connections/index.vue微信绑定；connections.ts','WechatCommandMain/CenterWechatControl → 中心binding/policy → sender/session → TASK → 中心结果 → WechatRenderer/分段发送；PcWechatService持状态','仅文本能力；登录、白名单、日预算、daemon和实际收发未验；原微信媒体也未实现。'),
('Better Harness与证据报告','harness.BetterHarnessRunner / CenterHarnessControl','会话命令/任务、审计/文件；tasks.ts、files.ts','/better-harness → PcCommandService登记HARNESS_RUN/TASK → NativeControlExecutor → BetterHarnessRunner → ARTIFACT/结果/审计','存在受控执行链，quick/normal与inline保留；真实审查效果/评分不能由生成JSON报告证明。'),
('模型Judge与位置平衡比较','eval.LlmJudge / PositionBalancedPairwiseJudge','无独立Judge页面；评测元数据后台接口','paicli-eval独立main/Java API → Judge协议/比较 → 报告；PcAuditController → PcConnectionService.evaluation仅导入报告元数据','库/独立评测实现已迁入；中心未自动调用Judge，不宣称网页一键运行。真实模型评判未验。'),
('AgentBench、冻结配方与安全校验','eval.benchmark.*；resources/benchmark；benchmarks/','无正式比赛控制页面；评测metadata接口','独立eval启动器 → admission/binding/relay/冻结generator → Python verifier/scoring → 报告；中心记录不代跑官方赛','当前参考28/28离线生成器含D5/E3/E4，旧planned结论失效；正式准入、真实基准与评分未执行。'),
('配置、依赖、打包、插件和外围资料','五模块POM；reference-tools/plugins；benchmarks；安全包装脚本','若依admin-web共用工程，无第二套Vue应用','ruoyi-paicli父模块 → core/runner/cli/eval/api；ruoyi-admin依赖api；资源随包，参考插件需明确安装/注册才执行','931项来源处置仅证源码覆盖；56插件文件未自动成为产品能力；无运行切换，完整admin构建受无关mixun阻断。'),
]

header = '''# 原功能与目标对应表

> 类型：原项目功能、迁移代码与调用链核对正文；版本：2.0；负责人：Agent；创建日期：2026-10-02；更新日期：2026-12-06。  
> 上游与唯一方案：[完整迁移设计](../完整迁移设计.md)。本表保存32组原功能的当前代码对应与断点；实施动作仍记入[实施记录](../开发记录/2026-10-03-完整迁移实施记录.md)，业务验收仍使用[原唯一记录](../证据/2026-10-03-完整功能与数据库/完整业务验收记录.md)，不另建阶段计划。

本次逐项追踪原项目入口、迁移后的分派、授权、实际执行、状态保存、结果回传与呈现，包含新版原功能增量。核对发现迁入代码仍有确定调用断点，不能称为全部功能已接通。下面“可追踪”仅代表静态调用链有实现与调用者；本次没有调用真实模型、写真实业务库、连接MCP/CDP/iLink或运行完整业务，不能将其记为业务通过。上一轮691项技术检查不覆盖本次发现的真实适配冲突。

**所有独立本地功能共用一个总边界：** `Main.main → RuntimeLauncher → Main.runStandalone` 当前明确返回3；完整原生 `runNative` 为保留的私有分支，没有公开入口调用。`LocalCodingSession`仅验证受限候选，不等于全功能本地装配。下面以联机链为主要核对对象，对本地原生实现的追踪不表示用户现在能启动使用。

机器证据：[执行核心](../证据/2026-12-06-全功能代码链路核对/执行核心核对.json)、[前后端与通道](../证据/2026-12-06-全功能代码链路核对/前后端通道核对.json)、[扩展与评测](../证据/2026-12-06-全功能代码链路核对/扩展与评测核对.json)。精确文件、方法、行号和审查限制保留在证据中；方法为主要定位，行号仅适用于该次源码摘要。

## 1. 全功能追溯

### 功能模块、工程和代码包怎样对应

“功能模块”是用户要完成的业务，例如智能编码、个人文件、模型与设置、MCP扩展；“前端工程”是共用的 `frontend/admin-web`；“前端代码包”在此指Vue目录、API文件、共享状态和类型文件，并非一个功能一个npm包。“后端功能模块”共用若依的 `ruoyi-paicli`；其中5个Maven子工程按职责拆分，不按32项功能各建一包。Java的 `package` 是子工程内部命名空间。原CLI项目没有若依Vue前端；评测、剪贴板、渲染器等能力没有独立网页并不自动构成漏迁，要看原入口和批准的目标入口是否完整。

| 层与工程 | 实际目录／包 | 职责及使用方式 |
|---|---|---|
| 前端业务页面 | [workbench](../../../../frontend/admin-web/src/views/paicli/workbench)、[knowledge](../../../../frontend/admin-web/src/views/paicli/knowledge)、[connections](../../../../frontend/admin-web/src/views/paicli/connections) | 当前三入口是智能编码、我的文件、模型与设置。`tasks`与`audit`保留任务明细/管理和审计用途，不等于新增默认菜单。 |
| 前端功能组件 | [components](../../../../frontend/admin-web/src/views/paicli/components)、[shared](../../../../frontend/admin-web/src/views/paicli/shared) | 会话、工具结果、审批、计划、图片、快照、个人目录及网页终端；hooks负责读取中心状态，不建立第二套任务真相。 |
| 前端接口与类型 | [api/paicli](../../../../frontend/admin-web/src/api/paicli)、[types/paicli.ts](../../../../frontend/admin-web/src/types/paicli.ts)、[types/paicli-terminal.ts](../../../../frontend/admin-web/src/types/paicli-terminal.ts) | sessions/tasks/events/files/personal/knowledge/connections/prompts/projectRules/audit/terminals等API，复用若依请求、认证与权限。 |
| 若依中心HTTP和业务 | [paicli-api](../../../../ruoyi-backend/ruoyi-paicli/paicli-api)；`com.ruoyi.paicli.controller/service/configuration/domain/mapper/migration` | Controller接权限与输入，Service持会话、任务、计划、审批、工具许可、记忆、产物和配置真相；PcRecord/PcTable/PcLedgerMapper沿用既有MySQL表。业务服务目前共处`.service`，不是独立微服务。 |
| 受控执行与协议适配 | [paicli-runner](../../../../ruoyi-backend/ruoyi-paicli/paicli-runner)；`com.paicli.runner` | RunnerEngine租约/恢复、NativeTaskExecutor/NativeControlExecutor执行、CenterToolRegistry许可/回执、托管凭据、目录锁、HttpCentralMemoryStore、PTY与兼容Runtime。 |
| 共用原生算法 | [paicli-core](../../../../ruoyi-backend/ruoyi-paicli/paicli-core)；`com.paicli.agent/tool/llm/memory/prompt/plan/policy/mcp/browser/skill/rag/snapshot/history/context/image/lsp/web` | Agent与原工具/协议实现，不能直接持有联机正式账本或绕过中心批准。包名不是能力已联机的证据。 |
| 终端及兼容通道 | [paicli-cli](../../../../ruoyi-backend/ruoyi-paicli/paicli-cli)；`com.paicli.cli/render/tui/runtime.api/runtime.task/wechat/harness` | Main/CenterCli、JLine、三渲染器、微信、Harness及原本地实现；center通过gateway转中心，local装配尚未开放。`runtime.task.TaskRunner`接口留core，其durable实现留CLI。 |
| 独立评测和配套资源 | [paicli-eval](../../../../ruoyi-backend/ruoyi-paicli/paicli-eval)；`com.paicli.eval/benchmark.*` | Judge、基准生成、relay/admission/scoring与资源；不自动在admin中执行。完整Java包/类/文件摘要见[包与入口清单](../证据/2026-12-06-全功能代码链路核对/包与入口清单.json)。 |

```mermaid
flowchart LR
  W[若依页面与API文件] --> A[paicli-api：权限与业务状态]
  C[CLI center／网页PTY／Runtime／微信] --> A
  A --> D[(原有MySQL中心账本与配置)]
  A --> R[paicli-runner：租约／许可／回执]
  R --> K[paicli-core：智能体／工具／扩展]
  K --> R
  R --> A
  A --> W
  E[paicli-eval独立评测] --> F[评测报告及可登记元数据]
```

页面状态由带cursor的事件长轮询与详情刷新更新，不能称为已实现WebSocket推流。网页PTY为另一条终端字节链，不替代会话消息接口。存储是中心 `PcTable → pc_*`：SESSION/TURN/MESSAGE/TASK/PLAN/PLAN_STEP、APPROVAL/TOOL_CALL/TOOL_RECEIPT、MEMORY/MEMORY_VERSION/CONTEXT_SUMMARY、INDEX_MANIFEST/SNAPSHOT/ARTIFACT、各CONFIG/BINDING、EVENT/SECURITY_AUDIT等。向量SQLite、SideGit内容及回执spool属于Runner缓存/内容/保全，不是第二个中心业务库。

### 32组原功能与当前链路

原代码包相对 `参考项目/paicli-main/src/main/java/com/paicli/`；没有标CLI或eval者默认迁到core同名包。表中Runner类默认 `com.paicli.runner`，Pc开头服务默认 `paicli-api/com.ruoyi.paicli.service`，Vue/API默认上述共用前端工程。

| 原功能 | 原代码及核心归属 | 前端功能／接口文件 | 迁移后的执行、保存与回显链 | 当前核对结果 |
|---|---|---|---|---|
'''

body = header + '\n'.join('| '+str(i)+'. '+n+' | `'+p+'` | '+v+' | '+c+' | '+s+' |' for i,(n,p,v,c,s) in enumerate(rows,1)) + '\n\n'
tools = old.split('## 2. 全部内置工具',1)[1].split('## 3. CLI 与通道命令完整对应',1)[0]
# 保留工具参数/规则细项，换掉旧行号与17项状态。
tools = tools[tools.index('| 工具与输入'):]
tools = re.sub(r'^\| `save_skill_reference[^\n]*\n', '', tools, flags=re.M)
tools = tools.replace('不是17内置之一','不是18内置之一').replace('`load_skill(name)`','`load_skill(name,file?,offset?,limit?)`').replace('`grep_code(pattern,path?,glob?,regex?,case_sensitive?,context_lines?,max_results?,head_limit?,max_chars?)`','`grep_code(pattern,path?,glob?,regex?,case_sensitive?,context_lines?,max_results?,head_limit?,max_chars?,offset?,output_mode?)`')
tools = tools.replace('| `revert_turn(offset?)`', '| `save_skill_reference(name,file,content,overwrite?)` | 新版第18项；经CenterToolRegistry已消费许可、approved Skill范围和中心资料保存，不写宿主用户Skill目录；限references下.md，默认追加 | 校验相对资料路径、正文/元数据、审批拒绝无写入、中心返回版本；本次仅静态追踪 |\n| `revert_turn(offset?)`')
body += '## 2. 全部内置工具\n\n当前18项由core `ToolRegistry`注册，中心资源 `paicli-api/src/main/resources/paicli/tool-registry.json`声明批准schema，Runner `CenterToolRegistry`包装。每项必须经过参数校验→提案/策略→批准（如需）→许可消费→实际核心/中心适配实现→回执/结果，不以schema存在当作执行完成。以下保留原规则与后续执行核对点，均不是本次业务通过结果。local候选只开放7项文件/命令类工具，不能套用联机18项覆盖结论。\n\n'+tools
commands = old.split('## 3. CLI 与通道命令完整对应',1)[1].split('## 4. 已知差距与资料不足',1)[0]
commands = commands[commands.index('| 命令族'):]
commands = re.sub(r'^\| `/resume[^\n]*\n|^\| `/mcp trust[^\n]*\n', '', commands, flags=re.M)
commands = commands.replace('（全部保留）','（原功能要求）').replace('| 后续验收 |','| 核对点／当前差异 |')
commands = commands.replace('| `/clear`', '| `/resume [会话]` | 新版解析器与ResumeCommandHandler已迁，Main原生分支有实现；CenterCli接受后中心无分派 | 确定漏接；网页重开会话不能代替CLI恢复语义 |\n| `/mcp trust <server>`、`/skill trust <name>` | 新版解析器/补全已有，PcCommandService.connection无trust分派 | MCP可走网页TRUST；Skill只能由中心注册/批准API准备；CLI仍缺 |\n| `/clear`',1)
commands = commands.replace('| `/mcp`、`restart/logs/disable/enable <server>`','| `/mcp`、`restart/logs/disable/enable <server>`')
commands = commands.replace('config视图保留，Key改中心只写secretRef并从终端输入/历史/审计脱敏，禁止明文落原config','原生参数语义保留在关闭的local分支；center直接拒绝--api-key，仅接受--secret-ref，密钥由若依安全配置管理')
commands = commands.replace('配置优先级与secret写入、保存失败不变','配置优先级、明文参数拒绝、secret-ref归属与保存失败不变')
commands = commands.replace('独立命令保留，daemon PID需核可执行路径和账号，不误杀其他Java','center daemon归一为中心托管通道，实际在Runner JVM内管理线程；原生PID守护进程实现仅保留在关闭的local分支')
commands = commands.replace('setup只绑定不常驻，daemon生命周期可回读','分别核对center线程生命周期与原生PID语义，不把托管通道当独立守护进程')
body += '## 3. CLI 与通道命令完整对应\n\n本表是完整命令族与原语义对应；实际center分派已逐枚举对照，明细见[前后端通道证据](../证据/2026-12-06-全功能代码链路核对/前后端通道核对.json)。CLI解析/补全、中心命令、微信消息命令是不同分派器，不能互相替代。所有local命令首先受入口返回3限制；下列原设计验收序号仅保留来源，不表示已执行。center新增`/approval`、`/approve`、`/reject`承接中心审批。\n\n'+commands
body += '''## 4. 已知差距与资料不足

### 必须处理的实际断点

以下来自真实分派、接口契约和调用顺序的静态对照，均未修改产品代码。严重度按业务影响表述，不把尚未运行的推导伪装为已复现。前三项涉及记忆，不是同一个问题。

| 顺序／影响 | 触发条件及确定断点 | 代码定位与结果 | 补齐方向及需要的验证 |
|---|---|---|---|
| 1. 高：纯文本问答在模型前失败 | 没有工具/目录的textOnly任务仍装配HttpCentralMemoryStore；Agent每轮无条件检索长期记忆，中心memory入口却明确拒绝textOnly（包括list） | `NativeTaskExecutor:130–132 → Agent:246–250 → MemoryManager.buildContextForQuery → MemoryRetriever.retrieveLongTerm → HttpCentralMemoryStore.list/exchange → PcRunnerContextService.memory:60–62`。拒绝转UncheckedIOException并使租约失效。`NativeTextOnlyTest:33`把memory模拟为空成功，未覆盖真实契约 | textOnly装配明确空只读记忆并禁止写，保留中心禁工具边界；使用真实中心拒绝契约验证首轮问答能到模型且无memory请求。 |
| 2. 高：显式浏览器记忆在模型前失败 | 干净会话输入“记住，以后复用已登录的Chrome”等匹配浏览器偏好的原话；Agent先走快捷storeFact，未经过save_memory许可消费 | `Agent.storeExplicitBrowserMemoryHint:744–756 → MemoryManager.storeFact → LongTermMemory.write → HttpCentralMemoryStore.write:49–52`。currentExecutionBinding缺toolCallId/permitToken，直接IllegalStateException | 保留无许可拒写，改走正常受控记忆工具或跳过联机快捷写；覆盖尚无工具消费、新会话/已有外部上下文与批准拒绝。 |
| 3. 中：本人global记忆不能进入正常联机检索 | HttpCentralMemoryStore.list仅发action=list，没有scope；API默认按PROJECT列记忆，NativeTaskExecutor又未使用context里已有的global快照 | `HttpCentralMemoryStore.list:36–37/exchange:88–99 → PcRunnerContextService.memory:61–62`，只取项目域；原LongTermMemory期望getAll后按项目可见性筛选 | 合并当前用户PERSONAL和当前项目可见条目，严格保留所有权/冻结隔离；验证同一用户跨目录global可见、别人不可见、项目条目不串。 |
| 4. 中：DeepSeek网页远程提取能力在适配层丢失 | 选择DeepSeek搜索后调用web_fetch；核心provider本来兼具PageFetcher，中心ManagedSearch却只实现SearchProvider | `NativeControlExecutor.ManagedSearch:770 → ToolRegistry.webFetcher:1169–1173` instanceof不成立，改走普通WebFetcher；`DeepSeekSearchProvider.fetchPage:113`不可经该联机链到达。不是所有web_fetch都空实现 | 包装层保留受控PageFetcher，并保持托管grant、URL策略、预算和usage；验证搜索与fetch均到指定provider，普通HTTP路径仍正确。 |
| 5. 高：新版/resume命令漏接 | center CLI提示/补全接受/resume并调用gateway.command，中心PcCommandService无resume分支 | `Main`原生RESUME分支约912；`CenterCli`命令表/分派 → `PcCommandService.execute` default未知命令。网页已有会话重开，但未提供原CLI恢复语义 | 接中心明确会话选择、归属和有界历史恢复；验证不存在/他人/损坏历史拒绝、重启续聊和同会话账本连续。 |
| 6. 中：/mcp trust、/skill trust漏分派 | 新版解析与补全已迁，中心connection分派只接受启停/重启等，不接受trust | `Main:772/821`保留原分支；`PcCommandService.connection:176–179` default未知连接命令。MCP网页TRUST→PcConnectionService:142是真替代入口；不能说整个MCP信任未实现 | 命令接明确等价批准流程或明确引导现有入口，不能默认信任；核对configHash变更、approve权限、版本冲突和拒绝不启动。 |
| 7. 中：新Skill批准/注册缺用户可达界面 | Skill页面只有查看/启停/重载；前端connections.ts无saveSkill；CLI trust又漏接。中心POST skills接口能校验正文SHA后置manifestApproved/trustHash，Runner也校验 | `PcConnectionService.validateConfig:43 → NativeTaskExecutor.approvedSkills:410–424`完整批准数据链存在，但普通页面用户不能完成首次登记；现有已登记Skill不因此失效 | 复用现有中心注册批准API补入口或明确受支持管理路径；验证上传/更新正文hash、用户权限、禁用/重载及同轮load。 |
| 8. 中：中心压缩开关无执行消费者 | 中心下发autoCompactionEnabled/sessionMemoryEnabled，NativeTaskExecutor未将其注入Agent的AutoCompactionManager | `PcRunnerContextService:22 → NativeTaskExecutor:130–132 → Agent:108 → AutoCompactionManager.sessionMemoryEnabledByConfiguration:132`，实验压缩仍读取JVM、环境、当前目录和宿主home的.env | 联机显式注入中心策略，本地按批准配置读取；验证中心开关优先、跨用户不受宿主配置影响及手动/自动压缩区别。 |
| 9. 中：历史装配缺累计容量门槛 | 长会话每页均合法，但Runner累计全部消息和原账本后才交给Agent压缩 | `NativeContextAssembler:25–54`两轮各最多10000页、每页200条，直接addAll；缺累计UTF-8字节/Token/媒体负载门槛 | 页数边界存在但不足以保证资源可控；加累计限制/可信摘要策略，验证大消息拒绝、固定截止、游标与账本完整性，不能静默截断正式历史。 |

### 整体尚未装配、行为差异和空实现边界

1. **独立local总体未完成。** `Main:217–232`公开返回3是显式门禁，不是漏掉某个文件。私有状态目录/权限、本地配置、完整核心装配、历史兼容与有界恢复、终端和正式入口仍待完成。不能简单解除门禁就称可用，必须完成原设计的装配和验证。
2. **MCP自动恢复未保留为中心自动能力。** 新版core已有stdio心跳/有限重启；中心 `NativeControlExecutor:402`将automaticLifecycleAllowed设为false，避免后台RPC越过已消费许可，目前只有显式受控restart。自动恢复、通知触发元数据刷新须采用中心受控策略才能补齐，不能删除保护直接恢复原行为。MCP日志有真实链：控制操作采集logs→CONNECTION_RESULT→PcRunnerService写MCP_CONFIG→API/命令读取；这是快照，不是连续日志流，不应误报永远空。
3. **微信仍有明确未实现提示。** 媒体输入被拒绝或提示只支持文本；`/send`在CenterWechatControl保留未实现提示，原WechatBridge同样未实现文件发送。不能把命令解析成功计为已发送，也不能把原本未实现的媒体当成本次迁移丢失。
4. **Runtime不是无限持续流。** CenterRuntimeApiServer.events当前为有界一次分页响应（最多200事件／1MiB），调用方必须携cursor继续请求；不是持续SSE会话。网页另有cursor长轮询。真实客户端是否兼容待测。
5. **评测不是中心自动比赛服务。** Judge和AgentBench有独立可执行实现；中心EVALUATION_RUN等元数据接口不自动启动真实Judge或正式比赛。新版参考已含28/28离线生成器，D5/E3/E4不再是旧planned；生成齐全不证明正式准入、真实模型成绩或Python verifier全流程通过。
6. **配套插件是来源覆盖，不是产品注册。** reference-tools/plugins保留两套插件56个文件；当前未自动注册/安装为若依或CLI能力。教程/网站/demo不替代正式管理端页面。启动器中秘密与旧机器路径使用安全包装替代，没有搬运原真实凭据。
7. **原项目明确未实现的范围。** MCP OAuth/sampling、完整语言服务器、Hooks、其他Skill目录兼容、运行中插话、完整exec CI与continue/fork/rewind/retry等路线图能力不因源码迁移自动成立。MCP资源订阅有协议/缓存接口，不能因此断言所有通知、重连、页面推送均完备。完整原边界与源码证据见扩展核对JSON。

### 尚未取得的运行证据

本次未执行真实模型、托管密钥/预算、数据库事务/事件消费、网页操作/截图、MCP两transport/CDP/embedding/iLink、剪贴板、Windows沙箱、真实ConPTY/resize/Ctrl-C、三种renderer、并发崩溃恢复或正式评测。源码追踪可以确认上述断点与已接路径，不能证明所有分支无缺陷。没有业务通过计数或用户接受结论。运行版未切换；完整ruoyi-admin装配仍被无关ruoyi-mixun缺失类型阻断，PaiCLI模块自身技术检查结果与此分开记录。

## 5. 源码清单边界

来源以当前本地参考HEAD `82b77a097ebf1ed0235e0f287a7b16eafb04f7b8`及保留的工作树差异为准，不声称远端最新版。原始源码位置、当前逐项处置和摘要见[全量来源与目标核对](../证据/2026-12-06-双模式重构实施/全量迁移-来源与目标核对.json)：931项来源覆盖仅证明有迁入/保留/替代/排除处置，不等于全功能接通。

本次[包与入口清单](../证据/2026-12-06-全功能代码链路核对/包与入口清单.json)精确列五个Maven工程下的Java包、类、源码路径与摘要，另列前端页面/组件/API/类型；[审查源码基线](../证据/2026-12-06-全功能代码链路核对/审查源码基线.json)供识别审查后漂移。三路分域JSON保存调用边、测试夹具偏差、原始发现和引用位置，正文第4节按同一断点去重；这些是机器证据，不是另一套业务状态。旧[源码核查清单](源码核查清单.csv)、[配置入口映射](原配置入口映射.csv)与首次source-migration-manifest保留来源追踪，不用旧数量或hash取代当前清单。

以后逐项核对时，以本表原编号找到功能及所属包，再沿入口→请求/参数→权限/许可→实际执行者→持久化/回执→前端或终端呈现核对。对应原功能有新分支时原位补行内说明；没有实际调用者、有固定空结果/未实现提示、异常吞掉、只存在schema/DTO/接口，均不能写已接通。代码变化先检查摘要和消费者，更新本表及所属机器证据，再在原业务验收章节执行受影响场景，不复制阶段计划或按聊天重建状态。

本次只修改核对文档与证据；未修复上述产品断点，未改源业务配置、运行包、账号或数据库，未执行Git写操作。后续仍沿设计Phase 0–7处理差距、验证与分发切换，不另建计划。
'''
body = body.replace('页面状态由带cursor', '前端状态装配文件位于 `views/paicli/` 根目录：`useSession.ts`负责会话、事件及详情，`usePersonalContext.ts`负责本人目录和就绪状态，`useOperations.ts`负责受控业务操作，`useTerminal.ts`负责终端会话；`useWorkspace.ts`保留旧工作区用途。`shared/`维护模型能力、注册输入、审批/恢复指纹、消息工具、导出及产物引用等共用转换，不是另一套全局业务store。\n\n页面状态由带cursor')
body = body.replace('PcCommandService.execute', 'PcCommandService.command')
body = re.sub(r'`([^`\n]*)`', lambda m: '`'+re.sub(r'(?<!\\)\|', r'\\|', m.group(1))+'`', body)
DOC.write_text(body, encoding='utf-8')
print(json.dumps({'rows':len(rows),'document':str(DOC)},ensure_ascii=False))
