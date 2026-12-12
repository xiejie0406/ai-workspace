package com.ruoyi.paiflow.mapper;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
public interface ToolCommunityMapper {
    List<Map<String,Object>> published();
    Map<String,Object> publication(@Param("tool")long tool);
    Map<String,Object> lockPublication(@Param("tool")long tool);
    int publish(@Param("tool")long tool,@Param("version")long version,@Param("owner")long owner,@Param("space")long space,@Param("name")String name);
    int updatePublication(@Param("tool")long tool,@Param("version")long version,@Param("owner")long owner,@Param("revision")long revision,@Param("state")String state,@Param("name")String name);
    List<Map<String,Object>> favorites(@Param("user")long user);
    int favorite(@Param("user")long user,@Param("kind")String kind,@Param("resource")String resource);
    int unfavorite(@Param("user")long user,@Param("kind")String kind,@Param("resource")String resource);
    List<Map<String,Object>> recent(@Param("user")long user);
    List<Map<String,Object>> usage();
    List<Map<String,Object>> favoriteCounts();
    int visit(@Param("user")long user,@Param("kind")String kind,@Param("resource")String resource);
    int feedback(@Param("user")long user,@Param("resource")String resource,@Param("name")String name,@Param("remark")String remark);
}
