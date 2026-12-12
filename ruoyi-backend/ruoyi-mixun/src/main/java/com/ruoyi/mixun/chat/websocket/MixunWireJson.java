package com.ruoyi.mixun.chat.websocket;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import java.util.Map;
import java.util.Set;

/** ID是客户端不可计算的字符串；不能由JavaScript浮点数截断长整型身份或投递编号。 */
final class MixunWireJson {
    private static final Set<String> IDS = Set.of(
            "id", "uid", "fromUid", "toUid", "groupId", "deliveryId", "relatedUid", "quoteMsgId");

    private MixunWireJson() { }

    static String encode(JSONObject envelope) {
        return JSON.toJSONString(copy(envelope));
    }

    private static Object copy(Object value) {
        if (value instanceof Map<?, ?> fields) {
            JSONObject result = new JSONObject();
            fields.forEach((key, item) -> {
                String name = String.valueOf(key);
                result.put(name, IDS.contains(name) && item != null ? String.valueOf(item) : copy(item));
            });
            return result;
        }
        if (value instanceof Iterable<?> items) {
            JSONArray result = new JSONArray();
            for (Object item : items) result.add(copy(item));
            return result;
        }
        return value;
    }
}
