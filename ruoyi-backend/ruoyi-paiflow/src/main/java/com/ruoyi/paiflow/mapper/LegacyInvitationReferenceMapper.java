package com.ruoyi.paiflow.mapper;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
public interface LegacyInvitationReferenceMapper {
 Map<String,Object> find(@Param("source")String source,@Param("legacy")long legacy);
 int insert(Map<String,Object> row);
}
