package com.ruoyi.mixun.integration;

import com.ruoyi.mixun.api.AdApi;
import com.ruoyi.mixun.service.kafka.ChannelKafkaSendFacadeService;
import com.ruoyi.mixun.config.kafka.KafkaConfig;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RemovedAdvertisingTest {
    @Test void everyLegacyRouteRejectsWithoutProviderOrEventDependencies() throws Exception {
        var api = new AdApi();
        assertEquals(0, api.getClass().getDeclaredFields().length,
                "兼容入口不得再依赖provider、用户、广告服务或事件发送器");
        assertEquals(Object.class, api.getClass().getSuperclass());
        for (var reply : java.util.List.of(api.adList(), api.adFeedback(),
                api.adClick(), api.adConnect())) {
            assertNotEquals(0, reply.getCode()); assertEquals("广告功能已移除", reply.getMsg());
            assertNull(reply.getData());
        }
        MockMvc mvc = MockMvcBuilders.standaloneSetup(api).build();
        for (String route : new String[]{"adList", "adFeedback", "adClick", "adConnect"}) {
            assertEquals(0, AdApi.class.getMethod(route).getParameterCount());
            mvc.perform(post("/mixun/api/ad/"+route).contentType("application/json").content("{broken-json"))
                    .andExpect(status().isOk()).andExpect(result -> assertTrue(result.getResponse()
                            .getContentAsString(java.nio.charset.StandardCharsets.UTF_8).contains("广告功能已移除")));
            var response = mvc.perform(post("/mixun/api/ad/"+route)
                    .contentType("application/json").content("{\"adId\":\"ignored\",\"phone\":\"synthetic-not-collected\",\"oaid\":\"unused\"}"))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(response.contains("广告功能已移除"));
            assertFalse(response.contains("synthetic-not-collected"));
            assertFalse(response.contains("unused"));
        }
    }

    @Test void sharedChannelsRemainButAdvertisingProducersAndTopicsAreRemoved() {
        assertTrue(Arrays.stream(ChannelKafkaSendFacadeService.class.getDeclaredMethods())
                .noneMatch(m -> m.getName().startsWith("sendKafkaAd")));
        assertTrue(Arrays.stream(KafkaConfig.class.getDeclaredFields())
                .noneMatch(f -> f.getName().startsWith("TOPIC_CHANNEL_AD_")));
        assertTrue(Arrays.stream(KafkaConfig.class.getDeclaredFields())
                .anyMatch(f -> Modifier.isStatic(f.getModifiers()) && f.getName().equals("TOPIC_CHANNEL_USER_RECHARGE")));
        assertTrue(Arrays.stream(KafkaConfig.class.getDeclaredFields())
                .anyMatch(f -> f.getName().equals("TOPIC_CHANNEL_USER_LOGIN")));
    }
}
