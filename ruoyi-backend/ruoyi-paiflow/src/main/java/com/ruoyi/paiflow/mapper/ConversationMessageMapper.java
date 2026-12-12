package com.ruoyi.paiflow.mapper;

import java.util.*;
import org.apache.ibatis.annotations.Param;

public interface ConversationMessageMapper {
    Map<String,Object> find(@Param("id")long id);
    Map<String,Object> request(@Param("chat")long chat,@Param("key")String key);
    int insert(Map<String,Object> row);
    List<Map<String,Object>> branches(@Param("root")long root,@Param("space")long space,@Param("owner")long owner);
    List<Map<String,Object>> list(@Param("chat")long chat,@Param("space")long space,@Param("owner")long owner);
    long unrepresented(@Param("chat")long chat,@Param("space")long space,@Param("owner")long owner);
}
