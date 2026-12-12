package com.ruoyi.paiflow.mapper;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
public interface WorkflowPublicationMapper {
    int invalidate(@Param("owner")long owner,@Param("workflow")long workflow,@Param("space")long space,@Param("preparation")String preparation,@Param("revision")long revision);
    long invalidated(@Param("owner")long owner,@Param("preparation")String preparation);
    List<Map<String,Object>> published(@Param("workflow")long workflow,@Param("space")long space);
}
