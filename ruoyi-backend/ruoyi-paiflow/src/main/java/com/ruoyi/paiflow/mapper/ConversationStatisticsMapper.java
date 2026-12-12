package com.ruoyi.paiflow.mapper;
import java.time.LocalDateTime;
import java.util.*;
import org.apache.ibatis.annotations.Param;
public interface ConversationStatisticsMapper {
 List<Map<String,Object>> facts(@Param("agent")long agent,@Param("space")long space,@Param("since")LocalDateTime since);
 List<Map<String,Object>> agentFacts(@Param("agent")long agent,@Param("space")long space,@Param("since")LocalDateTime since);
}
