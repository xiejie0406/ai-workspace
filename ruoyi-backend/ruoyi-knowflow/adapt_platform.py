"""若依接入的等价迁移；仅改本模块，不访问数据库/模型。"""
from pathlib import Path
import re
root=Path(__file__).parent
java=root/'src/main/java'
for p in root.rglob('*.java'):
    s=p.read_text(encoding='utf-8-sig').replace('com.ruoyi.knowflow.vendor','cn.knowflow.vendor')
    # 来源初始化保留为显式维护方法，退出容器自动生命周期。
    if p.name.endswith('SchemaInitializer.java'):
        s=s.replace('    @PostConstruct\n','')
    if p.name=='ErpLegacyTableConsolidator.java':
        s=s.replace('    @EventListener(ApplicationReadyEvent.class)\n','')
    if p.name=='FinanceProductionProperties.java':
        s=s.replace('schemaInit = true','schemaInit = false').replace('seedDataEnabled = true','seedDataEnabled = false').replace('requireUserContext = false','requireUserContext = true').replace('devUserFallbackEnabled = true','devUserFallbackEnabled = false')
    if p.name=='FinanceWebConfig.java':
        s=s.replace('"/erp/finance/**", "/erp-ai/finance/**"','"/knowflow/erp/finance/**", "/knowflow/erp-ai/finance/**"')
    if p.name=='FinanceUserContextInterceptor.java':
        start=s.index('        Long userId =')
        end=s.index('        FinanceUserContextHolder.set(context);',start)
        s=s[:start]+'''        var login = com.ruoyi.common.utils.SecurityUtils.getLoginUser();
        java.util.Set<String> roles = new java.util.LinkedHashSet<>();
        if (login.getUser().getRoles() != null) {
            login.getUser().getRoles().forEach(role -> roles.add(role.getRoleKey()));
        }
        if (com.ruoyi.common.utils.SecurityUtils.isAdmin(login.getUserId())) {
            roles.add(FinanceRoles.ADMIN);
        }
        FinanceUserContext context = new FinanceUserContext(login.getUserId(), login.getUsername(), roles,
                requestId, idempotencyKey, clientIp, userAgent, false);

'''+s[end:]
    if p.name=='WarehouseAnomalyScanScheduler.java':
        s=s.replace('@Component','@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="knowflow.background", name="enabled", havingValue="true")\n@Component',1)
    if p.name=='SpringAiAiInvoke.java':
        s=s.replace('@Component','@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="knowflow.demo", name="startup-enabled", havingValue="true")\n@Component',1)
    if p.name=='ToolRegistration.java':
        s=s.replace('        // 基础工具（始终加载）','        if (!Boolean.parseBoolean(System.getProperty("knowflow.tools.enabled", "false"))) {\n            return ToolCallbacks.from(new TerminateTool());\n        }\n\n        // 基础工具（显式启用后加载）')
    p.write_text(s,encoding='utf-8')
p=root/'ai-compat/pom.xml'
p.write_text(p.read_text(encoding='utf-8').replace('com.ruoyi.knowflow.vendor','cn.knowflow.vendor'),encoding='utf-8')
print('platform adaptations written')
