package com.ruoyi.mixun.util.rabbitmq;
import com.ruoyi.mixun.integration.MixunEnabled;
import com.ruoyi.mixun.util.kafka.KafkaSender;
import org.springframework.stereotype.Component;
/** Rabbit发送合同改为同库持久事件，延时参数保留在payload，不伪报已消费。 */
@Component("com.ruoyi.mixun.util.rabbitmq.RabbitSender") @MixunEnabled
public class RabbitSender {
 private final KafkaSender events;
 public RabbitSender(KafkaSender events){this.events=events;}
 public void send(String routeKey,Object msg){events.send(routeKey,com.alibaba.fastjson2.JSON.toJSONString(msg));}
 public void send(String exchange,String routeKey,Object msg,Long expireTime){events.send(exchange+":"+routeKey,com.alibaba.fastjson2.JSON.toJSONString(java.util.Map.of("message",msg,"delayMillis",expireTime==null?0:expireTime)));}
}
