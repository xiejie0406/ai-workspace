package com.ruoyi.paiflow.mapper;
import java.util.*;
import org.apache.ibatis.annotations.Param;
public interface KnowledgeProExecutionMapper {
 Map<String,Object> operation(@Param("id")String id);
 Map<String,Object> lockOperation(@Param("id")String id);
 Map<String,Object> request(@Param("run")String run,@Param("lease")String lease,@Param("attempt")int attempt,@Param("key")String key);
 List<Map<String,Object>> forRun(@Param("run")String run);
 List<Map<String,Object>> pending();
 long resourceCalls(@Param("run")String run,@Param("snapshot")String snapshot);
 int insertOperation(Map<String,Object> row);
 int updateOperation(Map<String,Object> row);
 int insertFrame(@Param("operation")String operation,@Param("seq")long seq,@Param("json")String json,@Param("bytes")int bytes);
 List<Map<String,Object>> frames(@Param("operation")String operation,@Param("after")long after,@Param("limit")int limit);
 long frameBytes(@Param("operation")String operation);
}
