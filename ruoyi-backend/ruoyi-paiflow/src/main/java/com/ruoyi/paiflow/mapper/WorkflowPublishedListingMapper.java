package com.ruoyi.paiflow.mapper;
import com.ruoyi.paiflow.domain.WorkflowRecord;
import java.util.*;
import org.apache.ibatis.annotations.Param;
public interface WorkflowPublishedListingMapper {
 List<Long> publishedIds(@Param("space")long space,@Param("ids")List<Long> ids);
 long count(@Param("space")long space,@Param("search")String search,@Param("exclude")String exclude,@Param("status")int status);
 List<WorkflowRecord> list(@Param("space")long space,@Param("search")String search,@Param("exclude")String exclude,@Param("status")int status,@Param("order")int order,@Param("offset")long offset,@Param("limit")int limit);
}
