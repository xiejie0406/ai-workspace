package com.ruoyi.mixun.util.kafka;
import com.ruoyi.mixun.integration.MixunEnabled;
import org.springframework.stereotype.Component;
import org.springframework.jdbc.core.JdbcTemplate;
/** 原渠道事件写入共享数据库中的密询事件账本，不再连接Kafka。 */
@Component("com.ruoyi.mixun.util.kafka.KafkaSender") @MixunEnabled
public class KafkaSender {
 private final @org.springframework.beans.factory.annotation.Qualifier("mixunJdbcTemplate") JdbcTemplate jdbc;
 public KafkaSender(@org.springframework.beans.factory.annotation.Qualifier("mixunJdbcTemplate") JdbcTemplate jdbc){this.jdbc=jdbc;}
 public void send(String topic,String data){jdbc.update("INSERT INTO mixun_local_event(topic,payload,status,created_at) VALUES (?,?,'PENDING',CURRENT_TIMESTAMP)",topic,data);}
 public void sendChannelKafka(String topic,String data){send(topic,data);}
}
