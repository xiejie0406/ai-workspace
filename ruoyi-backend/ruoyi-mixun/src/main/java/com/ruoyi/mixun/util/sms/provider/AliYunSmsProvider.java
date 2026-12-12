package com.ruoyi.mixun.util.sms.provider;

import com.aliyuncs.CommonRequest;
import com.aliyuncs.CommonResponse;
import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.IAcsClient;
import com.aliyuncs.exceptions.ClientException;
import com.aliyuncs.http.MethodType;
import com.aliyuncs.profile.DefaultProfile;
import com.ruoyi.mixun.util.sms.exception.SmsException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Objects;

@com.ruoyi.mixun.integration.MixunEnabled

@Component("com.ruoyi.mixun.util.sms.provider.AliYunSmsProvider")
@Slf4j
public class AliYunSmsProvider implements SmsProvider {

    @Value("${sms.access-key-id:}")
    private String accessKeyId;
    @Value("${sms.access-key-secret:}")
    private String accessKeySecret;
    /**
     * 在阿里云上备案的短信签名
     */
    @Value("${sms.sign-name:}")
    private String signName;
    /**
     * 阿里云验证码短信通用模板
     */
    @Value("${sms.template-code-login:}")
    private String templateCodeLogin;
    @Value("${sms.template-code-userinfo:}")
    private String templateCodeUserinfo;
    @Value("${sms.template-code-withdraw:}")
    private String templateCodeWithdraw;

    @Override
    public void send(String mobile, String data, Integer type) throws SmsException {
        DefaultProfile profile = DefaultProfile.getProfile("cn-hangzhou", accessKeyId, accessKeySecret);
        IAcsClient client = new DefaultAcsClient(profile);

        CommonRequest request = new CommonRequest();
        request.setSysDomain("dysmsapi.aliyuncs.com");
        request.setSysMethod(MethodType.POST);
        request.setSysVersion("2017-05-25");
        request.setSysAction("SendSms");
//        request.putQueryParameter("RegionId", "cn-hangzhou");
        request.putQueryParameter("PhoneNumbers", mobile);
        request.putQueryParameter("SignName", signName);
        type = Objects.isNull(type) ? 1 : type;
        String template = templateCodeLogin;
        if(type.equals(1)){
            template = templateCodeLogin;
        }else if(type.equals(2)){
            template = templateCodeUserinfo;
        }else{
            template = templateCodeWithdraw;
        }
        request.putQueryParameter("TemplateCode", template);
        request.putQueryParameter("TemplateParam", "{\"code\":\"" + data + "\"}");

        try {
            CommonResponse response = client.getCommonResponse(request);
        } catch (ClientException e) {
            log.error("短信供应商调用失败，错误代码={}", e.getErrCode());
            throw new SmsException("短信供应商调用失败");
        }
    }

}
