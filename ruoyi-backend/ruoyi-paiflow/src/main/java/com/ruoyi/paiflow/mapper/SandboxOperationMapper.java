package com.ruoyi.paiflow.mapper;
import com.ruoyi.paiflow.domain.SandboxOperationRecord;
import java.util.List;
import org.apache.ibatis.annotations.Param;
public interface SandboxOperationMapper {
    SandboxOperationRecord find(@Param("id")String id);
    SandboxOperationRecord lock(@Param("id")String id);
    SandboxOperationRecord request(@Param("run")String run,@Param("lease")String lease,@Param("attempt")int attempt,@Param("key")String key);
    List<SandboxOperationRecord> node(@Param("run")String run,@Param("lease")String lease,@Param("attempt")int attempt,@Param("node")String node);
    List<SandboxOperationRecord> forRun(@Param("run")String run);
    List<String> pending();
    int insert(SandboxOperationRecord row);
    int update(SandboxOperationRecord row);
}
