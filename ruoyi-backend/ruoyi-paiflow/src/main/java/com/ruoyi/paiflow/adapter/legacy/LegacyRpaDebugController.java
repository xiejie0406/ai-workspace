package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.RpaWorkerOperationService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
/** 原独立RPA后台调试端口，无原React独立页面；复用同一受控执行账本与共享流池。 */
@RestController @RequestMapping("/paiflow/legacy/api/rpa") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyRpaDebugController {
 private final RpaWorkerOperationService operations;private final LegacyDebugStreamService streams;
 public LegacyRpaDebugController(RpaWorkerOperationService operations,LegacyDebugStreamService streams){this.operations=operations;this.streams=streams;}
 @PostMapping(value="/debug",produces="text/event-stream")public SseEmitter debug(@RequestHeader("Authorization")String bearer,@RequestHeader(value="space-id",required=false)String space,@RequestHeader("X-PaiFlow-Request-Key")String key,@RequestHeader(value="Last-Event-ID",required=false)String cursor,@RequestBody JSONObject body){var session=streams.session(bearer);try(var reserved=streams.reserve(session)){var attachment=operations.startDebug(space,key,body,cursor);long after=operations.debugCursor(space,attachment,cursor);return reserved.open(after,next->operations.debugPage(space,attachment,next));}}
 @PostMapping("/debug/cancel")public LegacyResult<JSONObject> cancel(@RequestHeader(value="space-id",required=false)String space,@RequestHeader("X-PaiFlow-Request-Key")String key){return LegacyResult.success(operations.cancelDebug(space,key));}
}
