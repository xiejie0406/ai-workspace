package com.ruoyi.paiflow.mapper;
import java.time.LocalDateTime;import java.util.*;import org.apache.ibatis.annotations.Param;
public interface SpaceDeletionMapper {
 int lockOwner(@Param("owner")long owner);
 Map<String,Object> challenge(@Param("id")String id);Map<String,Object> lockChallenge(@Param("id")String id);
 Map<String,Object> request(@Param("space")long space,@Param("owner")long owner,@Param("key")String key);
 long recent(@Param("owner")long owner,@Param("since")LocalDateTime since);int insert(Map<String,Object> row);int update(Map<String,Object> row);
 Map<String,Object> attempt(@Param("challengeId")String id,@Param("key")String key);int insertAttempt(Map<String,Object> row);int finishAttempt(Map<String,Object> row);
 List<com.ruoyi.paiflow.domain.SandboxOperationRecord> sandboxOperations(@Param("space")long space);
 Map<String,Object> blockers(@Param("space")long space);int deleteEmpty(@Param("space")long space,@Param("owner")long owner,@Param("revision")long revision,@Param("actor")String actor);
 int deleteEmptyCorporate(@Param("space")long space,@Param("owner")long owner,@Param("revision")long revision,@Param("team")long team,@Param("actor")String actor);
}
