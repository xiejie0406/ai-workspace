package com.ruoyi.paiflow.mapper;

import java.util.Map;
import org.apache.ibatis.annotations.Param;

public interface McpMapper {
    Map<String,Object> find(@Param("space")long space,@Param("actor")long actor,@Param("key")String key);
    int insert(Map<String,Object> row);
    int finish(Map<String,Object> row);
}
