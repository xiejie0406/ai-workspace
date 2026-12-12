package com.ruoyi.paiflow.mapper;
import java.time.LocalDateTime;import java.util.*;import org.apache.ibatis.annotations.Param;
public interface WorkflowErrorMapper {
 List<Map<String,Object>> nodeEvents(@Param("workflow")long workflow,@Param("space")long space,@Param("since")LocalDateTime since,@Param("until")LocalDateTime until);
 List<Map<String,Object>> messageErrors(@Param("workflow")long workflow,@Param("space")long space,@Param("since")LocalDateTime since,@Param("until")LocalDateTime until);
}
