package com.yupi.yuaiagent.rag;



import jakarta.annotation.Resource;

import lombok.extern.slf4j.Slf4j;

import cn.knowflow.vendor.springai.document.Document;

import cn.knowflow.vendor.springai.embedding.EmbeddingModel;

import cn.knowflow.vendor.springai.vectorstore.SimpleVectorStore;

import cn.knowflow.vendor.springai.vectorstore.VectorStore;

import org.springframework.context.annotation.Bean;

import org.springframework.context.annotation.Configuration;



import java.io.File;

import java.util.List;



/**

 * 恋爱大师本地向量数据库配置类

 *

 * TODO: 使用 save()/load() 方法缓存向量，避免每次启动重新计算

 * TODO: 改为懒加载或异步初始化，加快应用启动速度

 * TODO: 支持增量添加/更新/删除文档

 * TODO: 根据文档长度动态决定是否切分

 * TODO: 添加文档加载失败的降级处理

 * TODO: 生产环境切换到 PgVector 或其他持久化向量数据库

 *

 * @author yupi

 * @see PgVectorVectorStoreConfig 生产环境向量存储配置

 * @see LoveAppRagCloudAdvisorConfig 云知识库配置

 */

@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="knowflow.rag.local", name="enabled", havingValue="true")
@org.springframework.context.annotation.Lazy
@Configuration

@Slf4j

public class LoveAppVectorStoreConfig {



    private static final String VECTOR_STORE_CACHE_FILE = "data/vector-store-cache.json";



    @Resource

    private LoveAppDocumentLoader loveAppDocumentLoader;



    @Resource

    private MyTokenTextSplitter myTokenTextSplitter;



    @Resource

    private MyKeywordEnricher myKeywordEnricher;



    /**

     * 创建并初始化恋爱大师向量存储 Bean

     *

     * @param dashscopeEmbeddingModel 阿里云 DashScope 文本嵌入模型，将文本转换为向量表示

     * @return 初始化完成的向量存储实例

     */

    @Bean

    VectorStore loveAppVectorStore(EmbeddingModel dashscopeEmbeddingModel) {

        SimpleVectorStore simpleVectorStore = SimpleVectorStore.builder(dashscopeEmbeddingModel).build();



        return simpleVectorStore;
    }

    /** 仅显式加载时执行文档增强与向量化；容器启动绝不自动调用。 */
    public void loadDocuments(VectorStore simpleVectorStore) {
        com.ruoyi.knowflow.KnowFlowToolGuard.requireEnabled();
        log.info("开始加载知识库文档...");



        List<Document> documentList = loveAppDocumentLoader.loadMarkdowns();

        log.info("加载了 {} 个文档", documentList.size());



        log.info("正在进行关键词增强...");

        List<Document> enrichedDocuments = myKeywordEnricher.enrichDocuments(documentList);



        log.info("正在向量化并存储文档...");

        simpleVectorStore.add(enrichedDocuments);



        log.info("向量存储初始化完成，共 {} 个文档", enrichedDocuments.size());

    }

}

