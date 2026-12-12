package com.ruoyi.paiflow.mapper;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
/** 仅投影当前生效的固定版本发布事实，不推断未实现渠道。 */
public interface AgentPublicationMapper {
    List<Map<String,Object>> states(@Param("space") long space,@Param("agent") Long agent);
}
