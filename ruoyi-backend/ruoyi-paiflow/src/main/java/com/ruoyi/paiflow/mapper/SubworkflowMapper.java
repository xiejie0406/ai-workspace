package com.ruoyi.paiflow.mapper;
import java.util.*;
import org.apache.ibatis.annotations.Param;
public interface SubworkflowMapper {
 Map<String,Object> operation(@Param("id")String id);
 Map<String,Object> parentOf(@Param("child")String child);
 List<Map<String,Object>> children(@Param("parent")String parent);
 List<Map<String,Object>> nodeOperations(@Param("parent")String parent,@Param("lease")String lease,@Param("attempt")int attempt,@Param("node")String node);
 Map<String,Object> request(@Param("parent")String parent,@Param("lease")String lease,@Param("attempt")int attempt,@Param("key")String key);
 long rootCount(@Param("root")String root);int insert(Map<String,Object> row);
 int recordTimeout(@Param("id")String id,@Param("expected")String expected,@Param("binding")String binding);
 java.time.LocalDateTime eventTime(@Param("run")String run,@Param("seq")long seq);
}
