package com.ruoyi.paiflow.controller;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.paiflow.service.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/** 原官方Tool路由；服务身份、固定Run上下文与普通工具正式入口完全相同。 */
@RestController @Anonymous @RequestMapping("/aitools/v1")
@ConditionalOnProperty(prefix="paiflow",name={"enabled","tools.enabled"},havingValue="true")
public class OriginalTtsController {
 private final WorkerIdentityService identities;private final OriginalTtsOperationAdapter adapter;
 public OriginalTtsController(WorkerIdentityService identities,OriginalTtsOperationAdapter adapter){this.identities=identities;this.adapter=adapter;}
 @PostMapping("/smarttts") public JSONObject synthesize(@RequestHeader(value="Authorization",required=false)String token,@RequestHeader("X-PaiFlow-Run-Id")String run,@RequestHeader("X-PaiFlow-Lease-Id")String lease,@RequestHeader("X-PaiFlow-Attempt")int attempt,@RequestHeader("X-PaiFlow-Node-Id")String node,@RequestHeader(value="X-PaiFlow-Iteration-Id",required=false)String iteration,@RequestHeader(value="X-PaiFlow-Node-Attempt",defaultValue="0")int nodeAttempt,@RequestHeader("X-PaiFlow-Request-Key")String key,@RequestBody JSONObject body){return adapter.start(run,identities.authenticate(token),lease,attempt,node,iteration,nodeAttempt,key,body);}
 @PostMapping("/smarttts/status") public JSONObject status(@RequestHeader(value="Authorization",required=false)String token,@RequestHeader("X-PaiFlow-Run-Id")String run,@RequestHeader("X-PaiFlow-Lease-Id")String lease,@RequestHeader("X-PaiFlow-Attempt")int attempt,@RequestHeader("X-PaiFlow-Node-Id")String node,@RequestHeader(value="X-PaiFlow-Node-Attempt",defaultValue="0")int nodeAttempt,@RequestHeader("X-PaiFlow-Operation-Id")String operation,@RequestHeader(value="X-PaiFlow-Iteration-Id",required=false)String iteration){return adapter.status(run,identities.authenticate(token),operation,lease,attempt,node,iteration,nodeAttempt,false);}
 @PostMapping("/smarttts/cancel") public JSONObject cancel(@RequestHeader(value="Authorization",required=false)String token,@RequestHeader("X-PaiFlow-Run-Id")String run,@RequestHeader("X-PaiFlow-Lease-Id")String lease,@RequestHeader("X-PaiFlow-Attempt")int attempt,@RequestHeader("X-PaiFlow-Node-Id")String node,@RequestHeader(value="X-PaiFlow-Node-Attempt",defaultValue="0")int nodeAttempt,@RequestHeader("X-PaiFlow-Operation-Id")String operation,@RequestHeader(value="X-PaiFlow-Iteration-Id",required=false)String iteration){return adapter.status(run,identities.authenticate(token),operation,lease,attempt,node,iteration,nodeAttempt,true);}
}
