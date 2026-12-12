from pathlib import Path
import re,json
root=Path(__file__).parent; java=root/'src/main/java'
src=Path(r'D:\编程导航项目\00AI超级智能体\yu-ai-agent\medical_backup')
for p in src.rglob('*.java'):
 s=p.read_text(encoding='utf-8-sig').replace('org.springframework.ai','cn.knowflow.vendor.springai')
 s=s.replace('.initializeSchema(true)','.initializeSchema(false)')
 if p.name=='MedicalVectorStoreConfig.java':
  s=s.replace('@Configuration','@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="knowflow.medical", name="vector-enabled", havingValue="true")\n@Configuration')
  s=s.replace('JdbcTemplate jdbcTemplate','@org.springframework.beans.factory.annotation.Qualifier("knowflowKnowledgeJdbcTemplate") JdbcTemplate jdbcTemplate')
 if '@RestController' in s:
  s=s.replace('@RestController','@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi(\'knowflow:access\')")\n@RestController',1)
  s=re.sub(r'@CrossOrigin\([^\n]*\)[^\n]*','',s)
  s=s.replace('"/api/medical','"/knowflow/medical')
  s=s.replace('@RequestParam(defaultValue = "1") Long doctorId','@RequestParam(required = false) Long doctorId').replace('@RequestParam Long doctorId','@RequestParam(required = false) Long doctorId')
  s=s.replace('.doctorId(doctorId)','.doctorId(com.ruoyi.common.utils.SecurityUtils.getUserId())')
  s=s.replace('return consultService.getHistory(doctorId, limit);','return consultService.getHistory(com.ruoyi.common.utils.SecurityUtils.getUserId(), limit);')
  s=s.replace('public ConsultResponse consultSync(@RequestBody ConsultRequest request) {','public ConsultResponse consultSync(@RequestBody ConsultRequest request) {\n        request.setDoctorId(com.ruoyi.common.utils.SecurityUtils.getUserId());')
 dst=java/'com/yupi/yuaiagent/medical'/p.relative_to(src);dst.parent.mkdir(parents=True,exist_ok=True);dst.write_text(s,encoding='utf-8')
# 拦截工具真实入口，包含直接new工具和Demo直接调用。
for p in (java/'com/yupi/yuaiagent/tools').glob('*.java'):
 if p.name in ('TerminateTool.java','ToolRegistration.java'): continue
 s=p.read_text(encoding='utf-8')
 pattern=r'(public\s+(?:static\s+)?[\w<>\[\].?,]+\s+\w+\s*\([^;{]*\)(?:\s*throws[^;{]+)?\s*\{)'
 s=re.sub(pattern,lambda m:m[0]+'\n        com.ruoyi.knowflow.KnowFlowToolGuard.requireEnabled();',s)
 p.write_text(s,encoding='utf-8')
# 来源条件插入必须是声明，不能误改Javadoc中的@Component字样。
p=java/'com/yupi/yuaiagent/demo/invoke/SpringAiAiInvoke.java'
s=p.read_text(encoding='utf-8')
s=s.replace('@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="knowflow.demo", name="startup-enabled", havingValue="true")\n@Component','@Component')
s=re.sub(r'(?m)^@Component\s*$', '@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="knowflow.demo", name="startup-enabled", havingValue="true")\n@Component',s)
p.write_text(s,encoding='utf-8')
p=java/'com/yupi/yuaiagent/knowflow/erp/pricecompare/service/DesktopPriceCompareClient.java'
s=p.read_text(encoding='utf-8').replace('${price-compare.desktop.token:yu-price-agent-local}','${price-compare.desktop.token:}')
s=s.replace('    private final String token;','    private final String token;\n    private final boolean enabled;')
s=s.replace('@Value("${price-compare.desktop.token:}") String token','@Value("${price-compare.desktop.token:}") String token,\n            @Value("${price-compare.desktop.enabled:false}") boolean enabled')
s=s.replace('        this.token = token;','        this.token = token;\n        this.enabled = enabled;')
s=s.replace('    public DesktopAgentHealth health() {','    public DesktopAgentHealth health() {\n        requireConfigured();')
s=s.replace('.uri("/api/health")','.uri("/api/health")\n                .header("X-Agent-Token", token)')
s=s.replace('    public PriceCompareResponse compare(PriceCompareRequest request) {','    public PriceCompareResponse compare(PriceCompareRequest request) {\n        requireConfigured();')
s=s.rsplit('}',1)[0]+'''    private void requireConfigured() {
        if (!enabled || token == null || token.isBlank() || token.equals("REDACTED") || token.equals("yu-price-agent-local")) {
            throw new IllegalStateException("比价桌面代理尚未显式启用并配置独立认证令牌");
        }
    }
}
'''
p.write_text(s,encoding='utf-8')
print('restored medical backup 9 classes; guarded tool methods; secured price compare')
