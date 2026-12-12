package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.framework.config.FastJson2JsonRedisSerializer;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 隔离验证平台真实序列化线格式；不连接Redis，不冒充Lua/外部渠道业务验收。 */
class WechatRedisSerializationTest {
    @Test void platformSerializerRequiresNestedBindingDecodeAndQuotedStringTimestampDecode() {
        var serializer=new FastJson2JsonRedisSerializer<Object>(Object.class);
        String owner="9007199254740993";String binding=JSONObject.of("ownerUserId",owner,"botId","9","spaceId","3").toJSONString();
        String wire=new String(serializer.serialize(binding),StandardCharsets.UTF_8);
        Object decodedOnce=JSON.parse(wire);assertInstanceOf(String.class,decodedOnce);
        assertEquals(owner,JSON.parseObject((String)decodedOnce).getString("ownerUserId"));
        String ownerArgument=new String(serializer.serialize(owner),StandardCharsets.UTF_8);
        assertEquals(owner,JSON.parse(ownerArgument));assertNotEquals(owner,ownerArgument);
        String timestamp="1796512000";String timestampWire=new String(serializer.serialize(timestamp),StandardCharsets.UTF_8);
        assertEquals(Long.parseLong(timestamp),Long.parseLong((String)JSON.parse(timestampWire)));
        // Lua SET原样保存ARGV；缓存读取继续由平台同一serializer解码。
        assertEquals(binding,serializer.deserialize(wire.getBytes(StandardCharsets.UTF_8)));
    }
}
