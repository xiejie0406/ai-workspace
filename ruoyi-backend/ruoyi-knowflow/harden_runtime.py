from pathlib import Path
import re
root=Path(__file__).parent
for p in (root/'src/main/java/com/yupi/yuaiagent').rglob('*.java'):
 s=p.read_text(encoding='utf-8')
 s=s.replace('${spring.ai.dashscope.api-key}', '${knowflow.ai.api-key:}').replace('${spring.ai.dashscope.api-key:}', '${knowflow.ai.api-key:}')
 if re.search(r'(?m)^@Configuration\s*$',s):
  s=re.sub(r'(?m)^@Configuration\s*$', '@org.springframework.context.annotation.Lazy\n@Configuration',s)
 if p.name=='LoveApp.java':
  s=s.replace('.advisors(new QuestionAnswerAdvisor(pgVectorVectorStore))', '.advisors(pgVectorVectorStore == null ? new cn.knowflow.vendor.springai.chat.client.advisor.api.Advisor[0] : new cn.knowflow.vendor.springai.chat.client.advisor.api.Advisor[] {new QuestionAnswerAdvisor(pgVectorVectorStore)})')
  s=s.replace('public String doChatWithRag(String message, String chatId) {','public String doChatWithRag(String message, String chatId) {\n        if (pgVectorVectorStore == null) throw new IllegalStateException("RAG向量存储未显式配置");')
 if p.name=='DemoConfig.java':
  s=s.replace('org.springframework.boot.web.client.RestTemplateBuilder','org.springframework.boot.restclient.RestTemplateBuilder')
 p.write_text(s,encoding='utf-8')
print('lazy config, module keys, optional base RAG hardened')
