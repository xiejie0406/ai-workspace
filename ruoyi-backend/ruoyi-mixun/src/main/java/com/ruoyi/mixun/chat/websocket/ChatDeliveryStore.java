package com.ruoyi.mixun.chat.websocket;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.mixun.integration.MixunEnabled;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

/** MySQL只保存消息投递状态；消息正文的业务事实仍由原聊天表持有。 */
@Repository
@MixunEnabled
public class ChatDeliveryStore {
    private final @org.springframework.beans.factory.annotation.Qualifier("mixunJdbcTemplate") JdbcTemplate jdbc;
    public ChatDeliveryStore(@org.springframework.beans.factory.annotation.Qualifier("mixunJdbcTemplate") JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record StoredRequest(String hash, JSONObject envelope) {}
    public record Delivery(long id, long recipient, JSONObject envelope) {}

    public StoredRequest findRequest(String key, long sender) {
        List<StoredRequest> rows = jdbc.query("SELECT request_hash,payload FROM w_mixun_chat_request WHERE message_key=? AND sender_uid=?",
            (rs, n) -> new StoredRequest(rs.getString(1), JSON.parseObject(rs.getString(2))), key, sender);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public void recordRequest(String key,String hash,long sender,JSONObject envelope) {
        jdbc.update("INSERT INTO w_mixun_chat_request (message_key,request_hash,sender_uid,payload,created_at) VALUES (?,?,?,?,CURRENT_TIMESTAMP)",key,hash,sender,envelope.toJSONString());
    }

    public void append(String key,long recipient) {
        jdbc.update("INSERT INTO w_mixun_chat_delivery (message_key,recipient_uid,status,attempts,next_attempt_at,created_at) VALUES (?,?,'PENDING',0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)",key,recipient);
    }

    public List<Delivery> pending(long recipient) {
        return jdbc.query("SELECT d.id,d.recipient_uid,r.payload FROM w_mixun_chat_delivery d JOIN w_mixun_chat_request r ON r.message_key=d.message_key WHERE d.recipient_uid=? AND d.status='PENDING' AND d.attempts<8 AND d.next_attempt_at<=CURRENT_TIMESTAMP ORDER BY d.id LIMIT 100",
            (rs, n) -> new Delivery(rs.getLong(1), rs.getLong(2), JSON.parseObject(rs.getString(3))), recipient);
    }

    public void attempted(long id, long recipient) {
        jdbc.update("UPDATE w_mixun_chat_delivery SET attempts=attempts+1,next_attempt_at=DATE_ADD(CURRENT_TIMESTAMP,INTERVAL 15 SECOND) WHERE id=? AND recipient_uid=? AND status='PENDING'", id, recipient);
    }

    public void reconnect(long recipient) {
        jdbc.update("UPDATE w_mixun_chat_delivery SET attempts=0,next_attempt_at=CURRENT_TIMESTAMP WHERE recipient_uid=? AND status='PENDING'", recipient);
    }

    public void revoke(long recipient,long id) {
        jdbc.update("UPDATE w_mixun_chat_delivery SET status='REVOKED' WHERE id=? AND recipient_uid=? AND status='PENDING'",id,recipient);
    }

    /** 收妥确认独立于已读：重复确认幂等，不能确认其他人的投递。 */
    public boolean acknowledge(long recipient, long id) {
        int changed=jdbc.update("UPDATE w_mixun_chat_delivery SET status='ACKED',ack_at=COALESCE(ack_at,CURRENT_TIMESTAMP) WHERE id=? AND recipient_uid=? AND status<>'REVOKED'",id,recipient);
        if(changed==1)return true;
        Long already=jdbc.queryForObject("SELECT COUNT(*) FROM w_mixun_chat_delivery WHERE id=? AND recipient_uid=? AND status='ACKED'",Long.class,id,recipient);
        return already!=null && already==1;
    }
}
