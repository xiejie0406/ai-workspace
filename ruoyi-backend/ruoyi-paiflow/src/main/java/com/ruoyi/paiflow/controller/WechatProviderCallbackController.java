package com.ruoyi.paiflow.controller;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.service.WechatCallbackService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
/** 仅这一签名系统回调公开；浏览器不能用authCallback或测试参数制造正式绑定。 */
@Anonymous
@RestController
@RequestMapping("/paiflow/legacy/api/wx/callback")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class WechatProviderCallbackController {
    private final WechatCallbackService callbacks;
    public WechatProviderCallbackController(WechatCallbackService callbacks){this.callbacks=callbacks;}
    @GetMapping(produces="text/plain;charset=UTF-8")
    public String challenge(@RequestParam(value="component_appid",required=false)String component,@RequestParam("msg_signature")String signature,@RequestParam String timestamp,@RequestParam String nonce,@RequestParam("echostr")String echo){return callbacks.challenge(component,signature,timestamp,nonce,echo);}
    @PostMapping(produces="text/plain;charset=UTF-8")
    public String receive(@RequestParam(value="component_appid",required=false)String component,@RequestParam("msg_signature")String signature,@RequestParam String timestamp,@RequestParam String nonce,@RequestBody String body){return callbacks.receive(component,signature,timestamp,nonce,body);}
    @ExceptionHandler(ServiceException.class)
    public org.springframework.http.ResponseEntity<String> failure(ServiceException exception){int code=exception.getCode()==null?500:exception.getCode();if(code<400 || code>599)code=500;return org.springframework.http.ResponseEntity.status(code).body("failure");}
}
