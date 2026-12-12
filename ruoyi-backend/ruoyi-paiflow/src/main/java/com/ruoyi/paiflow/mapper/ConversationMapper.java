package com.ruoyi.paiflow.mapper;

import java.util.*;
import org.apache.ibatis.annotations.Param;

public interface ConversationMapper {
    Map<String,Object> find(@Param("id")long id);
    Map<String,Object> lock(@Param("id")long id);
    Map<String,Object> latestRoot(@Param("space")long space,@Param("owner")long owner,@Param("agent")long agent);
    Map<String,Object> latestBranch(@Param("root")long root,@Param("owner")long owner);
    List<Map<String,Object>> list(@Param("space")long space,@Param("owner")long owner);
    int insert(Map<String,Object> row);
    int setRoot(@Param("id")long id);
    int restore(@Param("root")long root,@Param("owner")long owner);
    int deleteTree(@Param("root")long root,@Param("owner")long owner);
    long countRuns(@Param("chat")long chat,@Param("owner")long owner);
    Map<String,Object> request(@Param("chat")long chat,@Param("key")String key);
    Map<String,Object> byRun(@Param("run")String run);
    int link(Map<String,Object> row);
    int touch(@Param("id")long id);
}
