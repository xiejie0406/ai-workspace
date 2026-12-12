package com.ruoyi.paiflow.mapper;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
public interface ShareMapper {
    Map<String,Object> find(@Param("id")String id);
    Map<String,Object> lock(@Param("id")String id);
    Map<String,Object> byHash(@Param("hash")String hash);
    List<Map<String,Object>> active(@Param("space")long space,@Param("owner")long owner,@Param("agent")long agent,@Param("agentRevision")long agentRevision);
    int insert(Map<String,Object> row);
    int revoke(@Param("id")String id,@Param("revision")long revision);
}
