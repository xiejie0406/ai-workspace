package com.ruoyi.mixun.chat.websocket;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MixunWireJsonTest {
    @Test
    void allIdentityFieldsAreStringsEvenForSmallOrNestedIds() {
        JSONObject body = JSONObject.of("id", Long.MAX_VALUE, "uid", Long.MAX_VALUE - 1,
                "fromUid", 1L, "toUid", 2, "groupId", 3, "deliveryId", Long.MAX_VALUE - 2,
                "msgType", 1, "onlineCount", 7L, "msgContent", "文字与表情🙂",
                "userinfo", JSONObject.of("uid", Long.MAX_VALUE - 3),
                "quoteMsgItem", JSONObject.of("id", 4),
                "items", JSONArray.of(JSONObject.of("uid", 5)));
        JSONObject result = JSON.parseObject(MixunWireJson.encode(body));
        for (String name : new String[]{"id", "uid", "fromUid", "toUid", "groupId", "deliveryId"}) {
            assertInstanceOf(String.class, result.get(name), name);
        }
        assertEquals(Long.toString(Long.MAX_VALUE), result.get("id"));
        assertEquals(Long.toString(Long.MAX_VALUE - 3), result.getJSONObject("userinfo").get("uid"));
        assertEquals("4", result.getJSONObject("quoteMsgItem").get("id"));
        assertEquals("5", result.getJSONArray("items").getJSONObject(0).get("uid"));
        assertEquals(1, result.get("msgType"), "消息类型仍保持数字合同");
        assertInstanceOf(Number.class, result.get("onlineCount"), "非身份字段的计数仍保持数字合同");
        assertEquals("文字与表情🙂", result.get("msgContent"));
        assertInstanceOf(Long.class, body.get("id"), "不得修改存储快照或请求幂等哈希的原对象");
    }
}
