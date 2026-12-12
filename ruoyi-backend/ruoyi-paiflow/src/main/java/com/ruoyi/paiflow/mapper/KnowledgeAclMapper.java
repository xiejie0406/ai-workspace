package com.ruoyi.paiflow.mapper;
import java.util.*;
import org.apache.ibatis.annotations.Param;
public interface KnowledgeAclMapper {
 Map<String,Object> grant(@Param("repo")long repo,@Param("actor")long actor,@Param("space")long space);
 List<Map<String,Object>> grants(@Param("repo")long repo);
 List<Long> visibleRepositories(@Param("actor")long actor,@Param("space")long space);
 int insert(@Param("r")Map<String,Object> row);
 int activate(@Param("id")long id,@Param("revision")long revision);
 int revoke(@Param("id")long id,@Param("revision")long revision);
 Map<String,Object> source(@Param("instance")String instance,@Param("legacy")long legacy);
 int insertSource(@Param("r")Map<String,Object> row);
}
