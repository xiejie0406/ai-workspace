package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.service.*;
import java.util.List;
import java.util.Objects;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** 密钥只用于唯一固定App的invoke参数发现，不作为通用若依Bearer或平台用户会话。 */
@Anonymous
@RestController
@RequestMapping("/paiflow/legacy/open-api")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyOpenApiDescriptionController {
    private final ApiKeyService keys;private final PlatformExecutionIdentity identities;private final WorkflowService workflows;
    public LegacyOpenApiDescriptionController(ApiKeyService keys,PlatformExecutionIdentity identities,WorkflowService workflows){this.keys=keys;this.identities=identities;this.workflows=workflows;}
    @GetMapping("/workflow-io-info-list")
    public ResponseEntity<LegacyResult<List<JSONObject>>> describe(@RequestHeader(value="X-PaiFlow-API-Key",required=false)String token) {
        var key=keys.authenticate(token);var result=identities.asUser(key.getOwnerUserId(),()->{
            var app=keys.authorizedDescription(token);Long expectedRevision=app.getRevision(),expectedVersion=app.getWorkflowVersionId();var fixed=workflows.versionDetail(expectedVersion);if(!Objects.equals(fixed.getLong("workflowId"),app.getWorkflowId()) || !Objects.equals(fixed.getLong("spaceId"),app.getSpaceId()))throw new ServiceException("应用固定版本归属不一致",409);
            var io=WorkflowPublicationService.io(JSON.parseObject(fixed.getString("data")));io.put("applicationId",app.getId());io.put("workflowId",app.getWorkflowId());io.put("workflowVersionId",expectedVersion);io.put("workflowName",app.getName());io.put("workDescription",fixed.get("description"));
            var after=keys.authorizedDescription(token);if(!Objects.equals(after.getId(),app.getId()) || !Objects.equals(after.getRevision(),expectedRevision) || !Objects.equals(after.getWorkflowVersionId(),expectedVersion))throw new ServiceException("应用或密钥在读取期间发生变化",409);return List.of(io);
        });return ResponseEntity.ok().header("Cache-Control","no-store").body(LegacyResult.success(result));
    }
    @ExceptionHandler(ServiceException.class)
    public ResponseEntity<LegacyResult<Void>> failure(ServiceException error){int status=error.getCode()==null?500:error.getCode();if(status<400 || status>599)status=500;return ResponseEntity.status(status).header("Cache-Control","no-store").body(new LegacyResult<>(status,error.getMessage(),error.getMessage(),null));}
}
