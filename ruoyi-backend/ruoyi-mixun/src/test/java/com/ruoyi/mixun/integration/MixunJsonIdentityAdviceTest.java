package com.ruoyi.mixun.integration;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.MethodParameter;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;

class MixunJsonIdentityAdviceTest {
    private final ObjectMapper mapper=JsonMapper.builder().build();
    private final MixunJsonIdentityAdvice advice=new MixunJsonIdentityAdvice(mapper);
    private static final long BIG_ID=9_007_199_254_740_993L;
    static class Endpoints { public Object json(){return null;} }
    record AnnotatedBody(@JsonProperty("owner_id") long ownerId,
        @JsonFormat(pattern="yyyy-MM-dd",timezone="UTC") Date createdAt,int msgType,BigDecimal amount,
        int valid,boolean isValid,long total,@JsonIgnore String internal) {}

    private MethodParameter endpoint()throws Exception {return new MethodParameter(Endpoints.class.getDeclaredMethod("json"),-1);}
    private Object write(Object body,MethodParameter method,MediaType type)throws Exception {
        return advice.beforeBodyWrite(body,method,type,JacksonJsonHttpMessageConverter.class,null,null);
    }

    @Test void preservesAnnotationsDatesAndBusinessNumbersWhileStringifyingExactIdentity()throws Exception {
        AnnotatedBody original=new AnnotatedBody(BIG_ID,new Date(0),2,new BigDecimal("12.50"),1,true,7,"not-public");
        JsonNode result=(JsonNode)write(original,endpoint(),MediaType.APPLICATION_JSON);
        assertEquals("9007199254740993",result.get("owner_id").asString());assertTrue(result.get("owner_id").isString());
        assertEquals("1970-01-01",result.get("createdAt").asString());assertNull(result.get("internal"));
        assertTrue(result.get("msgType").isIntegralNumber());assertTrue(result.get("amount").isNumber());
        assertTrue(result.get("valid").isIntegralNumber());assertTrue(result.get("isValid").isBoolean());assertTrue(result.get("total").isIntegralNumber());
        assertEquals(BIG_ID,original.ownerId());
    }

    @Test void handlesNestedSqlMapsAndIdentityArraysOnACopy()throws Exception {
        JsonNode original=mapper.valueToTree(Map.of("data",List.of(Map.of("id",BIG_ID,"fromUid",BIG_ID,
            "related_uid",BIG_ID,"memberIds",List.of(BIG_ID,3L),"uids",List.of(BIG_ID),"ids",List.of(5L),
            "chatType",4,"grid",8,"valid",1,"amounts",List.of(12,34)))));
        JsonNode result=(JsonNode)write(original,endpoint(),MediaType.parseMediaType("application/vnd.mixun+json"));
        JsonNode row=result.get("data").get(0);
        for(String field:List.of("id","fromUid","related_uid"))assertEquals("9007199254740993",row.get(field).asString());
        for(String field:List.of("memberIds","uids","ids"))assertTrue(row.get(field).get(0).isString());
        for(String field:List.of("chatType","grid","valid"))assertTrue(row.get(field).isIntegralNumber());
        assertTrue(row.get("amounts").get(0).isIntegralNumber());assertNotSame(original,result);
        assertTrue(original.get("data").get(0).get("id").isIntegralNumber());
        assertTrue(original.get("data").get(0).get("memberIds").get(0).isIntegralNumber());
    }

    @Test void leavesOtherControllersDownloadsAndDisabledModuleUntouched()throws Exception {
        MethodParameter other=new MethodParameter(String.class.getMethod("substring",int.class),-1);
        Map<String,Object> body=Map.of("id",BIG_ID);
        assertFalse(advice.supports(other,JacksonJsonHttpMessageConverter.class));assertSame(body,write(body,other,MediaType.APPLICATION_JSON));
        assertFalse(advice.supports(endpoint(),StringHttpMessageConverter.class));
        assertSame(body,write(body,endpoint(),MediaType.APPLICATION_OCTET_STREAM));
        String text="download-or-string";byte[] bytes={1,2};ByteArrayResource resource=new ByteArrayResource(bytes);
        assertSame(text,write(text,endpoint(),MediaType.APPLICATION_JSON));assertSame(bytes,write(bytes,endpoint(),MediaType.APPLICATION_JSON));assertSame(resource,write(resource,endpoint(),MediaType.APPLICATION_JSON));
        new ApplicationContextRunner().withUserConfiguration(MixunJsonIdentityAdvice.class)
            .withBean(ObjectMapper.class,()->mapper).withPropertyValues("mixun.enabled=false")
            .run(context->{assertNull(context.getStartupFailure());assertTrue(context.getBeansOfType(MixunJsonIdentityAdvice.class).isEmpty());});
    }
}
