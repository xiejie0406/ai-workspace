//package com.ruoyi.listener;
//
//import com.alibaba.fastjson.JSON;
//import com.alibaba.fastjson.JSONArray;
//import com.alibaba.fastjson.JSONObject;
//import lombok.extern.slf4j.Slf4j;
//import org.apache.kafka.clients.consumer.ConsumerRecord;
//import org.redisson.api.RedissonClient;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.kafka.annotation.KafkaListener;
//import org.springframework.stereotype.Component;
//
//import java.util.List;
//import java.util.Optional;
//
//
//@Component
//@Slf4j()
//public class ChatMsgKafkaListener {
//    @Autowired
//    private RedissonClient redissonClient;
//
//    @KafkaListener(topics = {""}, groupId = "msgout")
//    public void handle(List<ConsumerRecord<String, String>> recordList) {
//        try {
//            JSONArray jsonArray = (JSONArray) JSONArray.parse(recordList.toString());
//            log.info("kafka消费 jsonArray：{} size：{}", jsonArray, jsonArray.size());
////            ack.acknowledge();//手动确认
//            jsonArray.forEach(record -> {
//                Optional<?> kafkaMessage = Optional.ofNullable(record.toString());
//                if (kafkaMessage.isPresent()) {
//                    Object message = kafkaMessage.get();
//
//                    log.info("ChatMsgKafkaListener 接收数据 message={}", message.toString());
//
//                    JSONObject jsonObject = JSON.parseObject(message.toString());
//                    JSONArray reclist = jsonObject.getJSONArray("reclist");
//                    Long uidFrom = jsonObject.getLong("uid");
//
//
//                    log.info("ChatMsgKafkaListener 处理完成 message={}", message.toString());
//                }
//            });
//        } catch (Exception e) {
//            log.error("ChatMsgKafkaListener 处理失败 {}", recordList, e);
//        }
//    }
//
//
//    //不指定group，默认取yml里配置的
//    @KafkaListener(topics = {"test"})
//    public void onMessage1(ConsumerRecord<?, ?> consumerRecord) {
//        Optional<?> optional = Optional.ofNullable(consumerRecord.value());
//        if (optional.isPresent()) {
//            Object msg = optional.get();
//            log.info("message:{}", msg);
//        }
//    }
//
//}
