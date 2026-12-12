package com.yupi.yuaiagent.medical.config;

import jakarta.annotation.Resource;
import cn.knowflow.vendor.springai.embedding.EmbeddingModel;
import cn.knowflow.vendor.springai.vectorstore.VectorStore;
import cn.knowflow.vendor.springai.vectorstore.pgvector.PgVectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import static cn.knowflow.vendor.springai.vectorstore.pgvector.PgVectorStore.PgDistanceType.COSINE_DISTANCE;
import static cn.knowflow.vendor.springai.vectorstore.pgvector.PgVectorStore.PgIndexType.HNSW;

/**
 * 医疗向量存储配置
 * 
 * 配置专门用于医学文档的向量数据库
 * 
 * @author yupi
 */
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="knowflow.medical", name="vector-enabled", havingValue="true")
@org.springframework.context.annotation.Lazy
@Configuration
public class MedicalVectorStoreConfig {
    
    /**
     * 创建医疗专用向量存储 Bean
     * 
     * 使用独立的表 medical_documents 存储医学文档向量
     * 与通用知识库分离，便于专业化管理
     */
    @Bean
    public VectorStore medicalVectorStore(
            @org.springframework.beans.factory.annotation.Qualifier("knowflowKnowledgeJdbcTemplate") JdbcTemplate jdbcTemplate, 
            EmbeddingModel dashscopeEmbeddingModel) {
        
        return PgVectorStore.builder(jdbcTemplate, dashscopeEmbeddingModel)
            .dimensions(1536)                      // DashScope 向量维度
            .distanceType(COSINE_DISTANCE)         // 余弦相似度
            .indexType(HNSW)                       // HNSW 索引加速检索
            .schemaName("public")
            .vectorTableName("medical_documents")  // 医疗专用表
            .initializeSchema(false)                // 结构由显式迁移负责，不在启动时建表
            .maxDocumentBatchSize(10000)
            .build();
    }
}
