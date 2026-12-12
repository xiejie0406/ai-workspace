package com.ruoyi.paiflow.mapper;
import java.util.*;import org.apache.ibatis.annotations.Param;
public interface ConversationAttachmentMapper {
 Map<String,Object> request(@Param("chat")long chat,@Param("key")String key);
 Map<String,Object> resourceRequest(@Param("space")long space,@Param("owner")long owner,@Param("kind")String kind,@Param("resource")long resource,@Param("key")String key);
 Map<String,Object> find(@Param("id")String id);Map<String,Object> lock(@Param("id")String id);int insert(Map<String,Object> row);
 List<Map<String,Object>> boundChatFiles(@Param("chat")long chat,@Param("space")long space,@Param("owner")long owner);
 long runContext(@Param("chat")long chat,@Param("run")String run,@Param("owner")long owner,@Param("space")long space);
 int insertAudio(Map<String,Object> row);
 int uploaded(@Param("id")String id,@Param("revision")long revision,@Param("size")long size,@Param("hash")String hash);
 int bind(@Param("id")String id,@Param("revision")long revision,@Param("key")String key);
 int unbind(@Param("id")String id,@Param("revision")long revision);
}
