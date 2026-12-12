package com.ruoyi.paiflow.mapper;
import java.util.*;
import org.apache.ibatis.annotations.Param;
/** 原类别关系与目录来源仅指向中心已有不可变模型版本。 */
public interface ModelMetadataMapper {
 Map<String,Object> custom(@Param("space")long space,@Param("owner")long owner,@Param("key")String key,@Param("hash")String hash);
 int insertCustom(@Param("r")Map<String,Object> row);
 int bind(@Param("version")long version,@Param("model")long model,@Param("space")long space,@Param("key")String key,@Param("source")String source,@Param("category")long category);
 List<Map<String,Object>> bindings(@Param("version")long version,@Param("space")long space);
 Map<String,Object> commonSource(@Param("instance")String instance,@Param("legacy")long legacy);
 int insertCommon(@Param("r")Map<String,Object> row);
 Map<String,Object> common(@Param("id")long id);
 List<Map<String,Object>> commons(@Param("space")long space,@Param("owner")long owner,@Param("name")String name);
}
