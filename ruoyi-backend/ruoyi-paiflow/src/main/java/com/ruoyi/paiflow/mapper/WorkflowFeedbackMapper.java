package com.ruoyi.paiflow.mapper;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
public interface WorkflowFeedbackMapper {
    int insert(Map<String,Object> row);
    List<Map<String,Object>> list(@Param("workflow")long workflow,@Param("owner")long owner,@Param("space")long space);
}
