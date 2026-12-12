from pathlib import Path
root=Path(__file__).parent/'src/main/java/com/yupi/yuaiagent'
p=root/'rag/LoveAppVectorStoreConfig.java';s=p.read_text(encoding='utf-8')
s=s.replace('// @Configuration','@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="knowflow.rag.local", name="enabled", havingValue="true")\n@org.springframework.context.annotation.Lazy\n@Configuration')
needle='        log.info("开始加载知识库文档...");'
i=s.index(needle)
s=s[:i]+'''        return simpleVectorStore;
    }

    /** 仅显式加载时执行文档增强与向量化；容器启动绝不自动调用。 */
    public void loadDocuments(VectorStore simpleVectorStore) {
        com.ruoyi.knowflow.KnowFlowToolGuard.requireEnabled();
'''+s[i:]
s=s.replace('        return simpleVectorStore;\n\n    }\n\n}', '    }\n\n}')
p.write_text(s,encoding='utf-8')
p=root/'rag/PgVectorVectorStoreConfig.java';s=p.read_text(encoding='utf-8').replace('pgVectorVectorStore(JdbcTemplate jdbcTemplate', 'pgVectorVectorStore(@org.springframework.beans.factory.annotation.Qualifier("knowflowKnowledgeJdbcTemplate") JdbcTemplate jdbcTemplate');p.write_text(s,encoding='utf-8')
p=root/'app/LoveApp.java';s=p.read_text(encoding='utf-8')
s=s.replace('pgVectorVectorStore == null ? new cn.knowflow.vendor.springai.chat.client.advisor.api.Advisor[0] : new cn.knowflow.vendor.springai.chat.client.advisor.api.Advisor[] {new QuestionAnswerAdvisor(pgVectorVectorStore)}', 'ragAdvisors()')
s=s.replace('if (pgVectorVectorStore == null) throw', 'if (pgVectorVectorStore == null && loveAppVectorStore == null) throw')
idx=s.rfind('}')
s=s[:idx]+'''    private cn.knowflow.vendor.springai.chat.client.advisor.api.Advisor[] ragAdvisors() {
        VectorStore store = pgVectorVectorStore != null ? pgVectorVectorStore : loveAppVectorStore;
        return store == null ? new cn.knowflow.vendor.springai.chat.client.advisor.api.Advisor[0]
                : new cn.knowflow.vendor.springai.chat.client.advisor.api.Advisor[] {new QuestionAnswerAdvisor(store)};
    }
'''+s[idx:]
p.write_text(s,encoding='utf-8')
print('local optional RAG preserved without startup vectorization')
