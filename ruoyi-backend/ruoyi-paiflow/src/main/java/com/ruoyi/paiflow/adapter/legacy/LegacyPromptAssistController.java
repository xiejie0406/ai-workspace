package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.PromptAssistService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
/** 原辅助入口复用登录流池；浏览器只提供原业务输入和同次重放编号。 */
@RestController
@RequestMapping("/paiflow/legacy/prompt")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyPromptAssistController {
 private final PromptAssistService assist;private final LegacyDebugStreamService streams;
 public LegacyPromptAssistController(PromptAssistService assist,LegacyDebugStreamService streams){this.assist=assist;this.streams=streams;}
 @PostMapping(value={"/enhance","/ai-generate","/ai-code"},produces="text/event-stream")
 public SseEmitter stream(jakarta.servlet.http.HttpServletRequest request,@RequestHeader("Authorization")String bearer,@RequestHeader(value="space-id",required=false)String space,@RequestHeader("X-PaiFlow-Request-Key")String key,@RequestHeader(value="Last-Event-ID",required=false)String cursor,@RequestBody JSONObject body){String path=request.getRequestURI();String purpose=path.substring(path.lastIndexOf('/')+1);var session=streams.session(bearer);try(var reservation=streams.reserve(session)){var attachment=assist.start(space,purpose,key,body,cursor);long after=assist.cursor(space,attachment,cursor);return reservation.open(after,next->assist.page(space,attachment,next));}}
 @PostMapping("/next-question-advice")
 public LegacyResult<JSONObject> advice(@RequestHeader(value="space-id",required=false)String space,@RequestHeader("X-PaiFlow-Request-Key")String key,@RequestBody JSONObject body){var attachment=assist.start(space,"next-question-advice",key,body,null);return LegacyResult.success(assist.advice(space,attachment));}
}
