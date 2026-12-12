package com.ruoyi.paiflow.mapper;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
public interface ToolDebugMapper {
    Map<String,Object> request(@Param("owner") long owner,@Param("tool") long tool,@Param("key") String key);
    Map<String,Object> find(@Param("id") String id);
    int insert(Map<String,Object> row);
    int finish(@Param("id") String id,@Param("state") String state,@Param("response") String response,@Param("failure") String failure);
}
