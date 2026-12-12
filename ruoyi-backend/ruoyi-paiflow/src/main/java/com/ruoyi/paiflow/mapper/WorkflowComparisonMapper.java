package com.ruoyi.paiflow.mapper;
import java.util.*;
import org.apache.ibatis.annotations.Param;
public interface WorkflowComparisonMapper {
    Map<String,Object> prompt(@Param("key")String key,@Param("space")long space);
    int clear(@Param("workflow")long workflow,@Param("owner")long owner,@Param("space")long space);
    int insert(Map<String,Object> row);
    List<Map<String,Object>> list(@Param("prompt")long prompt,@Param("owner")long owner,@Param("space")long space);
    long debugCount(@Param("workflow")long workflow,@Param("owner")long owner,@Param("comparison")String comparison);
    long retired(@Param("workflow")long workflow,@Param("owner")long owner,@Param("comparison")String comparison);
    int retire(@Param("workflow")long workflow,@Param("owner")long owner,@Param("comparison")String comparison);
}
