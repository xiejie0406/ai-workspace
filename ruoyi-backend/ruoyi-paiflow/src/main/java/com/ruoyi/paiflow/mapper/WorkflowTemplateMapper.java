package com.ruoyi.paiflow.mapper;
import java.util.*;
import org.apache.ibatis.annotations.*;
@Mapper
public interface WorkflowTemplateMapper {
 Map<String,Object> sourceGroup(@Param("source")String source,@Param("legacy")long legacy);
 Map<String,Object> sourceTemplate(@Param("source")String source,@Param("legacy")long legacy);
 int insertGroup(@Param("r")Map<String,Object> row);
 int insertTemplate(@Param("r")Map<String,Object> row);
 List<Map<String,Object>> groups();
 List<Map<String,Object>> list(@Param("actor")long actor,@Param("group")Long group,@Param("offset")long offset,@Param("limit")int limit);
 Map<String,Object> lock(@Param("id")long id);
 List<Map<String,Object>> byMaas(@Param("maas")long maas,@Param("source")String source);
}
