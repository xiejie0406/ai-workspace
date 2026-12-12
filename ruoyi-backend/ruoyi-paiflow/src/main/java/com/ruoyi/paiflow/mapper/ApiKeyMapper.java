package com.ruoyi.paiflow.mapper;
import com.ruoyi.paiflow.domain.ApiKeyRecord;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
public interface ApiKeyMapper {
    ApiKeyRecord find(@Param("id")String id);
    ApiKeyRecord lock(@Param("id")String id);
    ApiKeyRecord byHash(@Param("hash")String hash);
    List<ApiKeyRecord> list(@Param("space")long space,@Param("owner")long owner,@Param("offset")long offset,@Param("limit")int limit);
    long count(@Param("space")long space,@Param("owner")long owner);
    long activeCredentials(@Param("application")String application,@Param("version")long version,@Param("owner")long owner,@Param("now")java.util.Date now);
    int insert(ApiKeyRecord row);
    int update(ApiKeyRecord row);
    int revoke(@Param("id")String id,@Param("revision")long revision);
    int consume(@Param("id")String id,@Param("now")java.util.Date now);
    int resetWindow(@Param("id")String id,@Param("now")java.util.Date now);
    int bind(@Param("id")String id,@Param("application")String application,@Param("version")long version);
    int unbind(@Param("id")String id,@Param("application")String application);
    boolean bound(@Param("id")String id,@Param("application")String application,@Param("version")long version);
    List<String> applications(@Param("id")String id);
    Map<String,Object> request(@Param("id")String id,@Param("requestKey")String requestKey);
    int link(@Param("id")String id,@Param("application")String application,@Param("requestKey")String requestKey,@Param("hash")String hash,@Param("runId")String runId);
    Map<String,Object> publication(@Param("application")String application);
    int publish(@Param("application")String application,@Param("preparation")String preparation,@Param("version")long version,@Param("revision")long revision,@Param("owner")long owner,@Param("rate")int rate,@Param("now")java.util.Date now);
    int consumePublication(@Param("application")String application,@Param("now")java.util.Date now,@Param("cutoff")java.util.Date cutoff);
    int unpublish(@Param("application")String application,@Param("owner")long owner);
}
