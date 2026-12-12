package com.ruoyi.redisson;

import org.junit.jupiter.api.Test;
import org.redisson.api.RMap;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Set;
import java.util.concurrent.TimeUnit;

@SpringBootTest
public class RedissonTest {

    @Autowired
    private RedissonClient redissonClient;

    @Test
    public void testRList() {
        RMap<String, Set<String>> map = redissonClient.getMap("netty-chat:userList:circleId_uid");
        Set<String> uidList = map.get("3");
        uidList.add("1");
        map.expire(7, TimeUnit.DAYS);
        System.out.println(uidList);
    }

//    @Test
//    public void testRMap() {
//        RMap<String, String> map = redissonClient.getMap("myMap_uid");
//        LocalDateTime now = LocalDateTime.now();
//        // 创建一个日期时间格式器
//        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM.dd HH:mm");
//        // 使用格式器将LocalDateTime对象转换为字符串
//        String nowString = now.format(formatter);
//        map.put("1", nowString);
//        //可以实现覆盖操作
//        map.put("1", "11");
//        map.put("2", nowString);
//        // 设置过期时间
//        map.expire(10, TimeUnit.MINUTES);
//
//
//        // 获取所有值
//        Map<String, String> allEntries = map.readAllMap();
//
//        // 打印所有键值对
//        for (Map.Entry<String, String> entry : allEntries.entrySet()) {
//            System.out.println("Key: " + entry.getKey() + ", Value: " + entry.getValue());
//        }
//    }




//    @Test
//    public void testRBucket() {
////        LocalDateTime now = LocalDateTime.now();
////        LocalDateTime endOfDay = now.toLocalDate().atTime(23, 59, 59);
////        //2.会员5次机会
////        RBucket<Integer> M_bucket = redissonClient.getBucket("my8_26:2");
////        Integer count = M_bucket.get();
////        if (count == null) {
////            long expireTime = now.until(endOfDay, ChronoUnit.SECONDS);
////            M_bucket.set(5);
////            M_bucket.expire(expireTime, TimeUnit.SECONDS);
////        }else {
////            M_bucket.set(count - 1);
////            long expireTime = now.until(endOfDay, ChronoUnit.SECONDS);
////            M_bucket.expire(expireTime, TimeUnit.SECONDS);
////        }
//        RKeys keys = redissonClient.getKeys();
//        Iterable<String> keysToDelete = keys.getKeysByPattern("my8_26*");
//        for (String key : keysToDelete) {
//            redissonClient.getBucket(key).delete();
//        }
//
//    }



//    @Test
//    public void testRBucket() {
//        RBucket<String> bucket = redissonClient.getBucket("myBucket");
//        bucket.set("myValue");
//
//        // 设置过期时间
//        bucket.expire(30, TimeUnit.MINUTES);
//    }
//
//    @Test
//    public void testRSet() {
//        RSet<String> set = redissonClient.getSet("mySet");
//        set.add("value1");
//        set.add("value2");
//
//        // 设置过期时间
//        set.expire(15, TimeUnit.MINUTES);
//    }
//



}
