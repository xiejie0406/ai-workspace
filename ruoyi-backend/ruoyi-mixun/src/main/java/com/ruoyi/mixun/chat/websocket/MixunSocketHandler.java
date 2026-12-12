package com.ruoyi.mixun.chat.websocket;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.mixun.integration.MixunEnabled;
import com.ruoyi.mixun.security.UserTokenOperator;
import com.ruoyi.mixun.chat.service.impl.UserOnlineServiceImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** 原小程序JSON协议的同容器传输；成功回执只表示事务已提交，投递收妥由独立ACK确认。 */
@Component
@MixunEnabled
public class MixunSocketHandler extends TextWebSocketHandler {
    private static final long HEARTBEAT_TIMEOUT_MILLIS=90_000L;
    private static final Logger log=LoggerFactory.getLogger(MixunSocketHandler.class);
    private final UserTokenOperator tokens;
    private final ChatMessageService messages;
    private final ChatDeliveryStore deliveries;
    private final UserOnlineServiceImpl online;
    private final Map<Long,Map<String,WebSocketSession>> sessions=new ConcurrentHashMap<>();
    private final Map<String,Long> lastSeen=new ConcurrentHashMap<>();
    public MixunSocketHandler(UserTokenOperator tokens,ChatMessageService messages,ChatDeliveryStore deliveries,UserOnlineServiceImpl online) {
        this.tokens=tokens;this.messages=messages;this.deliveries=deliveries;this.online=online;
    }

    @Override public void afterConnectionEstablished(WebSocketSession raw) throws Exception {
        long uid=uid(raw);
        Map<String,WebSocketSession> current=sessions.computeIfAbsent(uid,key->new ConcurrentHashMap<>());
        if(current.size()>=3){raw.close(CloseStatus.POLICY_VIOLATION.withReason("同账号连接过多"));return;}
        raw.setTextMessageSizeLimit(4*1024*1024);
        WebSocketSession session=new ConcurrentWebSocketSessionDecorator(raw,10_000,4*1024*1024);
        current.put(raw.getId(),session);lastSeen.put(raw.getId(),System.currentTimeMillis());
        try {
            deliveries.reconnect(uid);online.userOnline(uid);drain(uid);
        } catch(RuntimeException ex) {
            current.remove(raw.getId());lastSeen.remove(raw.getId());
            if(current.isEmpty())sessions.remove(uid,current);
            raw.close(CloseStatus.SERVER_ERROR.withReason("消息存储未就绪"));
        }
    }

    @Override protected void handleTextMessage(WebSocketSession raw,TextMessage frame) throws Exception {
        WebSocketSession session=session(raw);if(session==null)return;
        JSONObject request=null;
        try {
            Long current=tokens.getUidByToken((String)raw.getAttributes().get("mixun.token"));
            long uid=uid(raw);
            if(current==null || current!=uid){session.close(CloseStatus.POLICY_VIOLATION.withReason("登录已失效"));return;}
            messages.assertConnectionAllowed(uid);
            lastSeen.put(raw.getId(),System.currentTimeMillis());
            request=JSON.parseObject(frame.getPayload());
            if(request==null)throw new IllegalArgumentException("消息格式错误");
            Long claimed=request.getLong("uid");
            if(claimed!=null && claimed!=uid)throw new IllegalArgumentException("发送身份不匹配");
            String type=request.getString("type");
            if("heartbeat".equals(type)) {
                online.userOnline(uid);send(session,JSONObject.of("type","heartbeat","serverTime",System.currentTimeMillis()));return;
            }
            if("ack".equals(type)) {
                Long id=request.getLong("deliveryId");
                if(id==null || id<=0 || !deliveries.acknowledge(uid,id))throw new IllegalArgumentException("投递记录不存在或无权确认");
                return;
            }
            if("sync".equals(type)) {deliveries.reconnect(uid);drain(uid);return;}
            ChatMessageService.Accepted accepted=messages.accept(uid,request);
            // Service代理已完成事务提交；重复msgId返回同一业务记录，不重复扣费。
            send(session,JSONObject.of("type","ack","msgId",accepted.envelope().getString("msgId"),"id",accepted.envelope().getLong("id")));
            for(Long recipient:accepted.recipients())drain(recipient);
        } catch(IllegalArgumentException ex) {
            send(session,JSONObject.of("type","error","msgId",request==null?null:request.getString("msgId"),"message",ex.getMessage()));
        } catch(Exception ex) {
            // 不记录消息正文、完整URI、令牌或数据库参数。
            log.warn("密询聊天处理失败，异常类型={}",ex.getClass().getSimpleName());
            send(session,JSONObject.of("type","error","msgId",request==null?null:request.getString("msgId"),"message","消息未完成处理，请稍后重试"));
        }
    }

    /** 离线不消耗次数；在线失败最多重试8次，重连/主动sync重新开始有界投递。 */
    public void drain(long uid) {
        Map<String,WebSocketSession> connected=sessions.get(uid);
        if(connected==null || connected.isEmpty())return;
        // 同一会员投递保序；慢连接不得占用所有会员的全局锁。
        synchronized(connected) {
        if(sessions.get(uid)!=connected)return;
        for(ChatDeliveryStore.Delivery delivery:deliveries.pending(uid)) {
            if(!messages.canReceive(uid,delivery.envelope())){deliveries.revoke(uid,delivery.id());continue;}
            JSONObject envelope=delivery.envelope();envelope.put("deliveryId",delivery.id());
            boolean attempted=false;
            for(WebSocketSession session:connected.values()) {
                if(!session.isOpen())continue;
                Long current=tokens.getUidByToken((String)session.getAttributes().get("mixun.token"));
                if(current==null || current!=uid){try{session.close(CloseStatus.POLICY_VIOLATION.withReason("登录已失效"));}catch(IOException ignored){}continue;}
                try{messages.assertConnectionAllowed(uid);}catch(IllegalArgumentException ex){try{session.close(CloseStatus.POLICY_VIOLATION.withReason("账号不可用"));}catch(IOException ignored){}continue;}
                attempted=true;
                try {send(session,envelope);} catch(IOException ex) { /* 保留PENDING，等待定时重试或重连补发 */ }
            }
            if(attempted)deliveries.attempted(delivery.id(),uid);
        }
        }
    }

    /** 在线只取现有真实连接与心跳，旧Redis在线缓存不能构造连接。 */
    public boolean isOnline(long uid) {
        Map<String,WebSocketSession> connected=sessions.get(uid);
        if(connected==null || connected.isEmpty())return false;
        long deadline=System.currentTimeMillis()-HEARTBEAT_TIMEOUT_MILLIS;
        for(WebSocketSession session:connected.values()) {
            if(!session.isOpen() || lastSeen.getOrDefault(session.getId(),0L)<deadline)continue;
            Long current=tokens.getUidByToken((String)session.getAttributes().get("mixun.token"));
            if(current==null || current!=uid)continue;
            try { messages.assertConnectionAllowed(uid); }
            catch(IllegalArgumentException denied) { return false; }
            return true;
        }
        return false;
    }

    @Scheduled(fixedDelay=5000)
    public void retryPending() {
        long deadline=System.currentTimeMillis()-HEARTBEAT_TIMEOUT_MILLIS;
        for(Map<String,WebSocketSession> userSessions:sessions.values()) for(WebSocketSession session:userSessions.values()) {
            if(lastSeen.getOrDefault(session.getId(),0L)<deadline)try{session.close(CloseStatus.SESSION_NOT_RELIABLE.withReason("心跳超时"));}catch(IOException ignored){}
        }
        for(Long uid:sessions.keySet())try{drain(uid);}catch(RuntimeException ex){log.warn("密询聊天投递暂不可用，异常类型={}",ex.getClass().getSimpleName());}
    }
    @Override public void afterConnectionClosed(WebSocketSession session,CloseStatus status) {
        long uid=uid(session);Map<String,WebSocketSession> connected=sessions.get(uid);
        lastSeen.remove(session.getId());
        if(connected!=null){connected.remove(session.getId());if(connected.isEmpty()){sessions.remove(uid,connected);online.userOffline(uid);}}
    }
    @Override public void handleTransportError(WebSocketSession session,Throwable error) throws Exception {
        if(session.isOpen())session.close(CloseStatus.SERVER_ERROR);
    }
    private WebSocketSession session(WebSocketSession raw){Map<String,WebSocketSession> map=sessions.get(uid(raw));return map==null?null:map.get(raw.getId());}
    private static long uid(WebSocketSession session){return ((Number)session.getAttributes().get("mixun.uid")).longValue();}
    private static void send(WebSocketSession session,JSONObject value)throws IOException {if(session.isOpen())session.sendMessage(new TextMessage(MixunWireJson.encode(value)));}
}
