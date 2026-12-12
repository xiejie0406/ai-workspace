package com.ruoyi.mixun.api;

import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.util.sms.SmsService;
import com.ruoyi.mixun.vo.SendSmsParam;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.vo.SendSmsParam;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.apache.commons.lang3.Validate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 短信验证码发送接口
 *
 * @author junjay
 */
@Api(tags = "短信相关")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.SmsApi")
@RequestMapping("/mixun/api/sms")
public class SmsApi extends BaseApi {

    @Autowired
    private SmsService smsService;

    @ApiOperation("短信验证码")
    @PostMapping(value = "/send")
    public Result<Void> send(@RequestHeader Map<String, String> headers, @RequestBody SendSmsParam sendSmsParam) {
        Integer type = sendSmsParam.getType();
        String mobile = sendSmsParam.getMobile();
//        Validate.notBlank(mobile, "手机号不能为空");
        if (mobile.isBlank()){
            return Result.failure("手机号不能为空");
        }
        boolean result = smsService.send(mobile, type);
        if (!result){
            return Result.failure("发送短信失败");
        }
        return Result.success();
    }

}
