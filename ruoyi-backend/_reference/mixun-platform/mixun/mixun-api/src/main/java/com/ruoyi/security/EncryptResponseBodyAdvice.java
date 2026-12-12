package com.ruoyi.security;

import com.ruoyi.common.Result;
import com.alibaba.fastjson.JSON;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * 响应体加解密类
 */
@ControllerAdvice
@ConditionalOnProperty(prefix = "plus-chat.crypto.response.encrypt", name = "enabled" , havingValue = "true", matchIfMissing = true)
public class EncryptResponseBodyAdvice implements ResponseBodyAdvice<Object> {

    @Autowired
    private Crypto crypto;

    @Override
    public boolean supports(MethodParameter methodParameter, Class<? extends HttpMessageConverter<?>> aClass) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter methodParameter, MediaType mediaType, Class<?
            extends HttpMessageConverter<?>> aClass, ServerHttpRequest serverHttpRequest,
                                  ServerHttpResponse serverHttpResponse) {
        boolean encrypt = NeedCrypto.needEncrypt(methodParameter);

        if (!encrypt) {
            return body;
        }

        if (!(body instanceof Result)) {
            return body;
        }

        // 只针对Result的data进行加密
        Result result = (Result) body;
        Object data = result.getData();
        if (null == data) {
            return body;
        }

        String xx;
        Class<?> dataClass = data.getClass();
        if (dataClass.isPrimitive() || (data instanceof String)) {
            xx = String.valueOf(data);
        } else {
            xx = JSON.toJSONString(data);
        }

        result.setData(crypto.encrypt(xx));
        return result;

//        return crypto.encrypt(JSONObject.toJSONString(body));
    }
}
