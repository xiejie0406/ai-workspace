package com.ruoyi.paiflow.mapper;
import java.util.*;import org.apache.ibatis.annotations.Param;
public interface PromptAssistMapper {
 List<Map<String,Object>> templates(@Param("code")String code,@Param("name")String name);
 Map<String,Object> request(@Param("space")long space,@Param("owner")long owner,@Param("purpose")String purpose,@Param("key")String key);
 Map<String,Object> find(@Param("id")String id);int insert(Map<String,Object> row);
}
