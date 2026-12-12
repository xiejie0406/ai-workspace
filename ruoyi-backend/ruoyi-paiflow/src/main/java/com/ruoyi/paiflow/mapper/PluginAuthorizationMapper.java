package com.ruoyi.paiflow.mapper;
import java.util.*;import org.apache.ibatis.annotations.Param;
public interface PluginAuthorizationMapper {Map<String,Object> request(@Param("space")long space,@Param("actor")long actor,@Param("key")String key);int insert(Map<String,Object> row);}
