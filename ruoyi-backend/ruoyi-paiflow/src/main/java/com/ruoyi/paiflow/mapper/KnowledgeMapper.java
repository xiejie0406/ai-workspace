package com.ruoyi.paiflow.mapper;
import com.ruoyi.paiflow.domain.KnowledgeRecord;
import java.util.List;
import org.apache.ibatis.annotations.Param;
public interface KnowledgeMapper {
 KnowledgeRecord repo(@Param("id") long id); KnowledgeRecord lockRepo(@Param("id") long id);
 List<KnowledgeRecord> repos(@Param("space") long space); int insertRepo(KnowledgeRecord row); int updateRepo(KnowledgeRecord row);
 KnowledgeRecord file(@Param("id") long id); KnowledgeRecord lockFile(@Param("id") long id);
 KnowledgeRecord source(@Param("source") String source);
 List<KnowledgeRecord> files(@Param("repo") long repo); int insertFile(KnowledgeRecord row); int updateFile(KnowledgeRecord row);
 KnowledgeRecord chunk(@Param("id") long id); List<KnowledgeRecord> chunks(@Param("file") long file);
 int insertChunk(KnowledgeRecord row); int updateChunk(KnowledgeRecord row);
 int insertJob(KnowledgeRecord row); int updateJob(KnowledgeRecord row); List<KnowledgeRecord> jobs(@Param("file") long file);
 List<String> snapshots();
 java.util.Map<String,Object> operation(@Param("id")String id);
 java.util.Map<String,Object> operationRequest(@Param("run")String run,@Param("lease")String lease,@Param("attempt")int attempt,@Param("key")String key);
 List<java.util.Map<String,Object>> nodeOperations(@Param("run")String run,@Param("lease")String lease,@Param("attempt")int attempt,@Param("node")String node);
 int insertOperation(java.util.Map<String,Object> row);int updateOperation(java.util.Map<String,Object> row);
 int insertHit(KnowledgeRecord row); List<KnowledgeRecord> hits(@Param("repo") long repo,@Param("actor") long actor);
}
