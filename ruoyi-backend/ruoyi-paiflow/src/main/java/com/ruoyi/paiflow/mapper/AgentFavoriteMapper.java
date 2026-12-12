package com.ruoyi.paiflow.mapper;
import org.apache.ibatis.annotations.Param;
/** 空间内私有智能体收藏；不是市场Catalog收藏或Provider关系。 */
public interface AgentFavoriteMapper {int favorite(@Param("space")long space,@Param("actor")long actor,@Param("agent")long agent);int remove(@Param("space")long space,@Param("actor")long actor,@Param("agent")long agent);int active(@Param("space")long space,@Param("actor")long actor,@Param("agent")long agent);long count(@Param("space")long space,@Param("agent")long agent);}
