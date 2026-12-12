package com.ruoyi.paiflow.mapper;
import com.ruoyi.paiflow.domain.CatalogRecord;
import java.util.List;
import org.apache.ibatis.annotations.Param;
public interface CatalogMapper {
    CatalogRecord find(@Param("id")long id,@Param("actor")long actor);
    CatalogRecord lock(@Param("id")long id);
    List<CatalogRecord> byAgent(@Param("agent")long agent,@Param("space")long space,@Param("actor")long actor);
    long countByApplication(@Param("application")String application,@Param("actor")long actor);
    long count(@Param("actor")long actor,@Param("types")List<Integer> types,@Param("search")String search,@Param("favorites")boolean favorites);
    List<CatalogRecord> list(@Param("actor")long actor,@Param("types")List<Integer> types,@Param("search")String search,@Param("favorites")boolean favorites,@Param("offset")long offset,@Param("limit")int limit);
    int insert(CatalogRecord row);
    int withdraw(@Param("id")long id,@Param("actor")long actor,@Param("revision")long revision);
    int favorite(@Param("id")long id,@Param("actor")long actor);
    int unfavorite(@Param("id")long id,@Param("actor")long actor);
}
