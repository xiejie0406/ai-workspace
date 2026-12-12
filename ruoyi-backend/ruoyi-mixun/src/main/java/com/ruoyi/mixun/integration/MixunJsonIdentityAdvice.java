package com.ruoyi.mixun.integration;

import java.io.File;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.core.MethodParameter;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.node.StringNode;

/** 只转换密询JSON响应中的标识，避免小程序/浏览器在JSON解析时丢失Long精度。 */
@RestControllerAdvice(basePackages="com.ruoyi.mixun")
@MixunEnabled
public class MixunJsonIdentityAdvice implements ResponseBodyAdvice<Object> {
    private static final Pattern CAMEL_ID=Pattern.compile(".+(?:Id|Uid|ID|UID|Ids|Uids|IDs|UIDs)$");
    private final ObjectMapper mapper;

    public MixunJsonIdentityAdvice(ObjectMapper mapper) { this.mapper=mapper; }

    @Override
    public boolean supports(MethodParameter returnType,Class<? extends HttpMessageConverter<?>> converterType) {
        return returnType.getContainingClass().getName().startsWith("com.ruoyi.mixun.")
            && JacksonJsonHttpMessageConverter.class.isAssignableFrom(converterType);
    }

    @Override
    public Object beforeBodyWrite(Object body,MethodParameter returnType,MediaType contentType,
        Class<? extends HttpMessageConverter<?>> converterType,ServerHttpRequest request,ServerHttpResponse response) {
        if(body==null || !supports(returnType,converterType) || !json(contentType)
            || body instanceof CharSequence || body instanceof byte[] || body instanceof ByteBuffer
            || body instanceof Resource || body instanceof InputStream || body instanceof File) return body;
        // 使用现有Jackson实例，保留字段注解、脱敏和日期配置；不修改缓存对象或幂等快照。
        JsonNode tree=mapper.valueToTree(body);
        return identities(tree.deepCopy(),false);
    }

    private static JsonNode identities(JsonNode node,boolean identityValue) {
        if(node.isIntegralNumber() && identityValue) return StringNode.valueOf(node.asString());
        if(node instanceof ObjectNode object) {
            // 写回同名属性不改变原树，但先保存属性名，避免依赖可变迭代器行为。
            for(String name:new ArrayList<>(object.propertyNames())) object.set(name,identities(object.get(name),identityField(name)));
        } else if(node instanceof ArrayNode array) {
            for(int i=0;i<array.size();i++) array.set(i,identities(array.get(i),identityValue));
        }
        return node;
    }

    private static boolean identityField(String name) {
        String lower=name.toLowerCase(Locale.ROOT);
        return lower.equals("id") || lower.equals("uid") || lower.equals("ids") || lower.equals("uids")
            || lower.endsWith("_id") || lower.endsWith("_uid") || lower.endsWith("_ids") || lower.endsWith("_uids")
            || CAMEL_ID.matcher(name).matches();
    }

    private static boolean json(MediaType type) {
        return type!=null && (type.getSubtype().equalsIgnoreCase("json") || type.getSubtype().toLowerCase(Locale.ROOT).endsWith("+json"));
    }

}
