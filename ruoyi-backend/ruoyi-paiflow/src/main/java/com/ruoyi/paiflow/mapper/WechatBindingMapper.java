package com.ruoyi.paiflow.mapper;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
public interface WechatBindingMapper {
    Map<String,Object> binding(@Param("component")String component,@Param("authorizer")String authorizer);
    Map<String,Object> lockBinding(@Param("component")String component,@Param("authorizer")String authorizer);
    Map<String,Object> bindingById(@Param("id")String id);
    List<Map<String,Object>> byBot(@Param("space")long space,@Param("agent")long agent);
    int insertBinding(Map<String,Object> row);
    int updateBinding(Map<String,Object> row);
    int revokeBinding(@Param("id")String id,@Param("revision")long revision,@Param("state")String state,@Param("eventTime")long eventTime,@Param("localTime")long localTime);
    Map<String,Object> event(@Param("hash")String hash);
    Map<String,Object> lockEvent(@Param("hash")String hash);
    int insertEvent(Map<String,Object> row);
    int finishEvent(@Param("hash")String hash,@Param("state")String state,@Param("outcome")String outcome,@Param("binding")String binding);
    int retryPureEvent(@Param("hash")String hash,@Param("cutoff")java.time.LocalDateTime cutoff);
}
