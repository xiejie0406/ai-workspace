package com.ruoyi.paiflow.mapper;
import java.util.*;import org.apache.ibatis.annotations.Param;
public interface EvaluationMetadataMapper {
 List<Map<String,Object>> autoAdded(@Param("workflow")long workflow,@Param("space")long space);
 Boolean firstTime(@Param("workflow")long workflow);
 int setFirstTime(@Param("workflow")long workflow,@Param("space")long space,@Param("actor")long actor,@Param("first")Boolean first);
 Map<String,Object> source(@Param("instance")String instance,@Param("uid")String uid,@Param("legacyId")long legacyId);
 Map<String,Object> importCounts(@Param("setId")long setId);
 int insertSet(Map<String,Object> row);int insertVersion(Map<String,Object> row);int insertData(Map<String,Object> row);
}
