package com.ruoyi.paiflow.mapper;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
public interface WorkflowNodeDebugMapper {
 int ensureActor(@Param("owner")long owner);Long lockActor(@Param("owner")long owner);
 Map<String,Object> find(@Param("owner")long owner,@Param("key")String key);
 int insert(@Param("owner")long owner,@Param("key")String key,@Param("space")long space,@Param("stop")int stop);
 int link(@Param("owner")long owner,@Param("key")String key,@Param("run")String run);
 int stop(@Param("owner")long owner,@Param("key")String key);
}
