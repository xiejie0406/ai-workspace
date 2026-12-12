package com.ruoyi.paiflow.mapper;
import java.util.*;import org.apache.ibatis.annotations.Param;
public interface McpEnvironmentMapper {Map<String,Object> request(@Param("space")long space,@Param("owner")long owner,@Param("key")String key);int insert(Map<String,Object> row);int checkpoint(Map<String,Object> row);int finish(Map<String,Object> row);}
