package com.yupi.yuaiagent.rag;



import jakarta.annotation.Resource;

import cn.knowflow.vendor.springai.document.Document;

import cn.knowflow.vendor.springai.embedding.EmbeddingModel;

import cn.knowflow.vendor.springai.vectorstore.VectorStore;

import cn.knowflow.vendor.springai.vectorstore.pgvector.PgVectorStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;



import javax.sql.DataSource;

import java.util.List;



import static cn.knowflow.vendor.springai.vectorstore.pgvector.PgVectorStore.PgDistanceType.COSINE_DISTANCE;

import static cn.knowflow.vendor.springai.vectorstore.pgvector.PgVectorStore.PgIndexType.HNSW;



/**

 * PgVector 向量数据库配置

 *

 * @author yupi

 */

@org.springframework.context.annotation.Lazy
@Configuration
@ConditionalOnProperty(name = "app.rag.pgvector.enabled", havingValue = "true")
public class PgVectorVectorStoreConfig {


    @Resource

    private LoveAppDocumentLoader loveAppDocumentLoader;



    @Bean

    public VectorStore pgVectorVectorStore(@org.springframework.beans.factory.annotation.Qualifier("knowflowKnowledgeJdbcTemplate") JdbcTemplate jdbcTemplate, EmbeddingModel dashscopeEmbeddingModel) {

        VectorStore vectorStore = PgVectorStore.builder(jdbcTemplate, dashscopeEmbeddingModel)

                .dimensions(1536)

                .distanceType(COSINE_DISTANCE)

                .indexType(HNSW)

                .initializeSchema(false)

                .schemaName("public")

                .vectorTableName("vector_store")

                .maxDocumentBatchSize(10000)

                .build();



        // 首次启动时不自动加载文档,避免重复插入,可通过 /demo/rag/documents/load 接口手动加载

        // List<Document> documents = loveAppDocumentLoader.loadMarkdowns();

        // vectorStore.add(documents);



        return vectorStore;

    }

}

