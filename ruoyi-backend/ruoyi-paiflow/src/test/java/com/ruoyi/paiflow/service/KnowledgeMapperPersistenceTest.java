package com.ruoyi.paiflow.service;
import com.ruoyi.paiflow.domain.KnowledgeRecord;
import com.ruoyi.paiflow.mapper.KnowledgeMapper;
import java.nio.file.*;
import java.sql.Timestamp;
import java.util.UUID;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
public class KnowledgeMapperPersistenceTest {
 public static Timestamp utcNow(){return Timestamp.from(java.time.Instant.now());}
 @Test void actualMetadataSegmentsIndexProofAndCasRoundTrip()throws Exception{
 var data=new JdbcDataSource();data.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
 try(var connection=data.getConnection();var statement=connection.createStatement()){
 statement.execute("CREATE ALIAS UTC_TIMESTAMP FOR 'com.ruoyi.paiflow.service.KnowledgeMapperPersistenceTest.utcNow'");
 String sql=Files.readString(Path.of("sql/035-paiflow-knowledge.sql")).replaceAll("(?m)^--.*$","").replace(" CHARACTER SET ascii COLLATE ascii_bin","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4","");for(String ddl:sql.split(";"))if(!ddl.isBlank())statement.execute(ddl);
 statement.execute("CREATE TABLE paiflow_workflow_version(resource_snapshots_json LONGTEXT)");
 }
 var config=new Configuration(new Environment("test",new JdbcTransactionFactory(),data));try(var input=getClass().getResourceAsStream("/mapper/paiflow/KnowledgeMapper.xml")){assertNotNull(input);new XMLMapperBuilder(input,config,"KnowledgeMapper.xml",config.getSqlFragments()).parse();}
 try(var session=new SqlSessionFactoryBuilder().build(config).openSession(true)){
 var mapper=session.getMapper(KnowledgeMapper.class);var repo=new KnowledgeRecord();repo.setSpaceId(10L);repo.setOwnerUserId(7L);repo.setName("knowledge");repo.setDescription("");repo.setIcon("");repo.setColor("");repo.setEmbeddedModel("");repo.setIndexType("");repo.setTag("AIUI-RAG2");repo.setEnabled(1);repo.setVisibility(0);repo.setEnableAudit(false);repo.setIsTop(0);repo.setRevision(0L);repo.setDeleted(0);repo.setTagsJson("[\"tag\"]");assertEquals(1,mapper.insertRepo(repo));assertEquals("[\"tag\"]",mapper.repo(repo.getId()).getTagsJson());assertEquals(0,mapper.repos(11).size());
 var file=new KnowledgeRecord();file.setRepoId(repo.getId());file.setParentId(0L);file.setName("a.txt");file.setSourceId("source-fixed");file.setType("txt");file.setSize(3L);file.setContent("abc");file.setIsFile(1);file.setStatus(2);file.setEnabled(1);file.setState("SLICED");file.setReason("");file.setSliceConfig("{}");file.setRevision(0L);file.setDeleted(0);file.setTagsJson("[]");assertEquals(1,mapper.insertFile(file));file.setIndexDocumentId("derived-v1");assertEquals(1,mapper.updateFile(file));assertEquals(0,mapper.updateFile(file));session.clearCache();assertEquals("derived-v1",mapper.file(file.getId()).getIndexDocumentId());
 var chunk=new KnowledgeRecord();chunk.setRepoId(repo.getId());chunk.setFileId(file.getId());chunk.setContent("abc");chunk.setPayloadJson("{\"references\":{\"image\":\"source\"}}");chunk.setChunkIndex(0);chunk.setEnabled(1);chunk.setRevision(0L);chunk.setDeleted(0);assertEquals(1,mapper.insertChunk(chunk));assertEquals(chunk.getPayloadJson(),mapper.chunk(chunk.getId()).getPayloadJson());
 var job=new KnowledgeRecord();job.setRepoId(repo.getId());job.setFileId(file.getId());job.setOwnerUserId(7L);job.setKind("EMBEDDING");job.setState("DISPATCHING");job.setReason("");job.setResponseJson("{\"documentId\":\"derived-v1\"}");job.setRevision(0L);assertEquals(1,mapper.insertJob(job));job.setState("EFFECT_UNKNOWN");assertEquals(1,mapper.updateJob(job));assertEquals(0,mapper.updateJob(job));session.clearCache();assertEquals(job.getResponseJson(),mapper.jobs(file.getId()).get(0).getResponseJson());assertEquals("EFFECT_UNKNOWN",mapper.jobs(file.getId()).get(0).getState());
 var hit=new KnowledgeRecord();hit.setRepoId(repo.getId());hit.setOwnerUserId(7L);hit.setQuery("q");hit.setResponseJson("[]");assertEquals(1,mapper.insertHit(hit));assertEquals(1,mapper.hits(repo.getId(),7).size());assertEquals(0,mapper.hits(repo.getId(),8).size());
 }
 }
}
