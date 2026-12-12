package com.ruoyi.security;

import com.ruoyi.common.Result;
import com.ruoyi.util.ZipUtils;
import com.alibaba.fastjson.JSON;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@ControllerAdvice
public class CompressResponseBodyAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter methodParameter, Class<? extends HttpMessageConverter<?>> aClass) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object o, MethodParameter methodParameter, MediaType mediaType, Class<?
            extends HttpMessageConverter<?>> aClass, ServerHttpRequest serverHttpRequest,
                                  ServerHttpResponse serverHttpResponse) {
        //判断响应体是否需要压缩，类或者方法上面是否注解了CompressResponse
        boolean needCompress = NeedCompress.needCompress(methodParameter);

        if (!needCompress) {
            return o;
        }

        if (!(o instanceof Result)) {
            return o;
        }

        // 只针对Result的data进行加密，主要对响应体的data压缩
        Result result = (Result) o;
        Object data = result.getData();
        if (null == data) {
            return o;
        }

        String xx;
        Class<?> dataClass = data.getClass();
        if (dataClass.isPrimitive() || (data instanceof String)) {
            xx = String.valueOf(data);
        } else {
            xx = JSON.toJSONString(data);
        }

        result.setData(ZipUtils.gzip(xx));
        return result;
    }

}
