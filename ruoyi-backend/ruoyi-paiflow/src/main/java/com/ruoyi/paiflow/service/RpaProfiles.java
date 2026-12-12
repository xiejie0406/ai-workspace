package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSON;
/** 当前批准用途的值快照，避免可变配置对象在网络请求中途换目标。 */
final class RpaProfiles {
 private RpaProfiles(){}
 static RpaRuntimeProperties.Profile freeze(RpaRuntimeProperties.Profile profile){return JSON.parseObject(JSON.toJSONString(profile),RpaRuntimeProperties.Profile.class);}
 static String hash(RpaRuntimeProperties.Profile profile){var value=JSON.parseObject(JSON.toJSONString(profile));for(String key:java.util.List.of("name","category","debugAllowed","debugDailyLimit"))value.remove(key);return RunJsonBoundary.hashFull(value);}
}
