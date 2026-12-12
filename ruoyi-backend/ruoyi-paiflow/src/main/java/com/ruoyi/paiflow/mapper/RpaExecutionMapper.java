package com.ruoyi.paiflow.mapper;
import java.util.*;
import org.apache.ibatis.annotations.Param;
public interface RpaExecutionMapper {
 Map<String,Object> project(@Param("id")String id);
 Map<String,Object> projectByVersion(@Param("assistant")long assistant,@Param("revision")long revision,@Param("project")String project,@Param("version")String version,@Param("profile")String profile);
 Map<String,Object> currentProject(@Param("assistant")long assistant,@Param("project")String project);
 int insertProject(Map<String,Object> row);
 int clearCurrent(@Param("assistant")long assistant);
 int pointCurrent(@Param("assistant")long assistant,@Param("project")String project,@Param("snapshot")String snapshot);
 Map<String,Object> operation(@Param("id")String id);
 Map<String,Object> lockOperation(@Param("id")String id);
 Map<String,Object> request(@Param("run")String run,@Param("lease")String lease,@Param("attempt")int attempt,@Param("key")String key);
 Map<String,Object> debugRequest(@Param("space")long space,@Param("owner")long owner,@Param("key")String key);
 long debugCancelled(@Param("space")long space,@Param("owner")long owner,@Param("key")String key);
 int cancelDebugKey(@Param("space")long space,@Param("owner")long owner,@Param("key")String key);
 long debugStopCount(@Param("owner")long owner,@Param("since")java.time.LocalDateTime since);
 long debugPending(@Param("owner")long owner);
 long debugCount(@Param("owner")long owner,@Param("since")java.time.LocalDateTime since);
 int lockDebugActor(@Param("owner")long owner);
 List<Map<String,Object>> forRun(@Param("run")String run);
 List<Map<String,Object>> pending();
 long resourceCalls(@Param("run")String run,@Param("snapshot")String snapshot);
 int insertOperation(Map<String,Object> row);
 int updateOperation(Map<String,Object> row);
 int insertFrame(@Param("operation")String operation,@Param("seq")long seq,@Param("json")String json,@Param("bytes")int bytes);
 List<Map<String,Object>> frames(@Param("operation")String operation,@Param("after")long after,@Param("limit")int limit);
 long frameBytes(@Param("operation")String operation);
}
