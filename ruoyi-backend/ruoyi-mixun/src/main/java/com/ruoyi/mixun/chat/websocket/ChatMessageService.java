package com.ruoyi.mixun.chat.websocket;

import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruoyi.mixun.integration.MixunEnabled;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.service.business.*;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.*;

/** 保留原私聊、群聊、附近聊和圈子聊业务表，统一事务处理消息、扣费和待投递记录。 */
@Service
@MixunEnabled
public class ChatMessageService {
    private static final Map<String,Integer> TYPES=Map.of("privateChat",1,"groupChat",2,"broadcastChat",3,"circleChat",4);
    private final IMessageSyncService messages;
    private final IChatGroupMessageService groupMessages;
    private final IChatGroupUserService members;
    private final IChatGroupService groups;
    private final IChatUserListService conversations;
    private final IUserinfoService profiles;
    private final IUserWalletBalanceService wallet;
    private final ChatDeliveryStore deliveries;
    private final @org.springframework.beans.factory.annotation.Qualifier("mixunJdbcTemplate") JdbcTemplate jdbc;
    private final RedissonClient redis;
    private final ObjectProvider<NearbyRoomLocator> nearbyLocator;

    public ChatMessageService(IMessageSyncService messages,IChatGroupMessageService groupMessages,
        IChatGroupUserService members,IChatGroupService groups,IChatUserListService conversations,
        IUserinfoService profiles,IUserWalletBalanceService wallet,ChatDeliveryStore deliveries,
        @org.springframework.beans.factory.annotation.Qualifier("mixunJdbcTemplate") JdbcTemplate jdbc,RedissonClient redis,ObjectProvider<NearbyRoomLocator> nearbyLocator) {
        this.messages=messages;this.groupMessages=groupMessages;this.members=members;this.groups=groups;
        this.conversations=conversations;this.profiles=profiles;this.wallet=wallet;this.deliveries=deliveries;
        this.jdbc=jdbc;this.redis=redis;this.nearbyLocator=nearbyLocator;
    }
    public record Accepted(JSONObject envelope, Set<Long> recipients) {}

    @com.ruoyi.mixun.integration.MixunTransactional
    public Accepted accept(long sender,JSONObject input) throws Exception {
        String type=input.getString("type");
        Integer chatType=TYPES.get(type);
        if(chatType==null) throw new IllegalArgumentException("不支持的聊天类型");
        Long claimed=input.getLong("uid");
        if(claimed!=null && claimed!=sender) throw new IllegalArgumentException("发送身份不匹配");
        String msgId=input.getString("clientMsgId");
        if(msgId==null || msgId.isBlank()) msgId=input.getString("msgId");
        if(msgId==null || !msgId.matches("[A-Za-z0-9_.:-]{1,128}")) throw new IllegalArgumentException("消息编号不合法");
        String content=input.getString("msgContent");
        Integer msgType=input.getInteger("msgType");
        if(content==null || content.isBlank() || content.length()>3_000_000) throw new IllegalArgumentException("消息内容为空或过长");
        if(msgType==null || msgType<1 || msgType>4) throw new IllegalArgumentException("消息类型不合法");
        int opType=Optional.ofNullable(input.getInteger("opType")).orElse(Optional.ofNullable(input.getInteger("optype")).orElse(1));
        if(opType<1 || opType>4) throw new IllegalArgumentException("消息操作不合法");
        Long recipient=input.getLong("toUid"),groupId=input.getLong("groupId");
        if(chatType==1 && (recipient==null || recipient<=0 || recipient==sender)) throw new IllegalArgumentException("私聊接收人不合法");
        if(chatType!=1 && (groupId==null || groupId<=0)) throw new IllegalArgumentException("聊天室编号不合法");
        // 同一发送者的并发请求串行核验；整个事务提交前不会发送成功回执。
        List<Long> users=chatType==1
            ? jdbc.query("SELECT uid FROM w_user WHERE uid IN (?,?) ORDER BY uid FOR UPDATE",(rs,n)->rs.getLong(1),sender,recipient)
            : jdbc.query("SELECT uid FROM w_user WHERE uid=? FOR UPDATE",(rs,n)->rs.getLong(1),sender);
        if(!users.contains(sender)) throw new IllegalArgumentException("用户不存在");
        assertAccount(sender);
        JSONObject envelope=new JSONObject();
        envelope.put("type",type);envelope.put("uid",sender);envelope.put("fromUid",sender);
        envelope.put("toUid",recipient);envelope.put("groupId",groupId);envelope.put("msgId",msgId);
        envelope.put("clientMsgId",msgId);envelope.put("chatType",chatType);envelope.put("msgType",msgType);
        envelope.put("opType",opType);envelope.put("optype",opType);envelope.put("msgContent",content);
        envelope.put("quoteMsgId",input.getString("quoteMsgId"));
        envelope.put("longitude",coordinate(input,"longitude",180));envelope.put("latitude",coordinate(input,"latitude",90));
        String requestKey=sender+":"+msgId;
        String hash=hash(envelope.toJSONString());
        ChatDeliveryStore.StoredRequest previous=deliveries.findRequest(requestKey,sender);
        if(previous!=null) {
            if(!previous.hash().equals(hash)) throw new IllegalArgumentException("消息编号已用于其他内容");
            return new Accepted(previous.envelope(),Set.of(sender));
        }
        // 群行作为本地事务锁，避免多个发言者并发创建同一成员未读/会话记录。
        if(chatType==2)jdbc.queryForList("SELECT id FROM w_chat_group WHERE id=? FOR UPDATE",groupId);
        Set<Long> recipients=recipients(sender,type,recipient,groupId,true);
        recipients.add(sender);
        int cost=0;
        if(chatType==1) {
            if(count("SELECT COUNT(*) FROM w_user_remark WHERE uid=? AND related_uid=?",recipient,sender)==0) {
                long unanswered=messages.count(new QueryWrapper<MessageSync>().eq("from_uid",sender).eq("to_uid",recipient).eq("chat_type",1).eq("is_unread",1));
                if(unanswered>29) throw new IllegalArgumentException("未回复消息过多，请等待对方回复");
                cost=unanswered==0?0:1<<(int)unanswered;
            }
        } else if(chatType==3) {
            int local=nearbyLocal(sender,groupId);
            envelope.put("islocaluser",local);cost=local==0?1:0;
        }
        if(cost>0 && !Objects.equals(wallet.aggregatePayment(sender,cost,"聊天消耗",21),1)) throw new IllegalArgumentException("密币余额不足，请先进行模拟充值");
        Date now=new Date();Long id;
        if(chatType==2) {
            ChatGroupMessage row=new ChatGroupMessage();row.setFromUid(sender);row.setGroupId(groupId);
            row.setMsgId(msgId);row.setQuoteMsgId(input.getString("quoteMsgId"));row.setMsgContent(content);
            row.setMsgType(msgType);row.setOpType(opType);row.setChatType(2L);row.setMsgTime(now);row.setCreateTime(now);row.setIsUnread(1);
            if(!groupMessages.save(row)) throw new IllegalStateException("群消息保存失败");id=row.getId();
            for(Long uid:recipients) {
                touchConversation(uid,null,groupId);
                if(uid!=sender) incrementGroupUnread(uid,groupId);
            }
        } else {
            MessageSync row=new MessageSync();row.setFromUid(sender);row.setToUid(recipient);row.setGroupId(groupId);
            row.setMsgId(msgId);row.setQuoteMsgId(input.getString("quoteMsgId"));row.setMsgContent(content);
            row.setChatType(chatType.longValue());row.setMsgType(msgType);row.setOpType(opType);
            row.setLongitude(envelope.getDouble("longitude"));row.setLatitude(envelope.getDouble("latitude"));
            row.setMsgTime(now);row.setCreateTime(now);row.setIsUnread(1);
            if(!messages.save(row)) throw new IllegalStateException("消息保存失败");id=row.getId();
            if(chatType==1) {
                touchConversation(sender,recipient,null);touchConversation(recipient,sender,null);
                if(count("SELECT COUNT(*) FROM w_user_remark WHERE uid=? AND related_uid=?",sender,recipient)==0)
                    jdbc.update("INSERT INTO w_user_remark (uid,related_uid,create_time,update_time) VALUES (?,?,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)",sender,recipient);
            }
        }
        envelope.put("id",id);envelope.put("msgTime",new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(now));
        envelope.put("userinfo",publicProfile(sender));
        if(input.getString("quoteMsgId")!=null && !input.getString("quoteMsgId").isBlank()) envelope.put("quoteMsgItem",quote(sender,envelope));
        deliveries.recordRequest(requestKey,hash,sender,envelope);
        for(Long uid:recipients) deliveries.append(requestKey,uid);
        return new Accepted(envelope,recipients);
    }

    public void assertConnectionAllowed(long uid) {
        List<Map<String,Object>> rows=jdbc.queryForList("SELECT status FROM w_user WHERE uid=?",uid);
        if(rows.isEmpty())throw new IllegalArgumentException("用户不存在");
        Object status=rows.get(0).get("status");
        if(status instanceof Number n && n.intValue()!=0)throw new IllegalArgumentException("账号不可用");
    }
    private void assertAccount(long uid) {
        List<Map<String,Object>> rows=jdbc.queryForList("SELECT status,gag_status FROM w_user WHERE uid=?",uid);
        if(rows.isEmpty()) throw new IllegalArgumentException("用户不存在");
        Object status=rows.get(0).get("status"),gag=rows.get(0).get("gag_status");
        if(status instanceof Number n && n.intValue()!=0) throw new IllegalArgumentException("账号不可用");
        if(gag instanceof Number n && n.intValue()==1) throw new IllegalArgumentException("账号已被禁言");
    }
    private Set<Long> recipients(long sender,String type,Long toUid,Long groupId,boolean sending) {
        Set<Long> recipients=new LinkedHashSet<>();
        if("privateChat".equals(type)) {
            if(count("SELECT COUNT(*) FROM w_user WHERE uid=?",toUid)==0) throw new IllegalArgumentException("接收用户不存在");
            if(blocked(toUid,sender)) throw new IllegalArgumentException("对方已屏蔽当前用户");
            recipients.add(toUid);return recipients;
        }
        if("groupChat".equals(type)) {
            ChatGroup group=groups.getById(groupId);
            if(group==null || (group.getStatus()!=null && group.getStatus()!=0)) throw new IllegalArgumentException("群聊不存在或已停用");
            ChatGroupUser me=members.getOne(new QueryWrapper<ChatGroupUser>().eq("group_id",groupId).eq("uid",sender).last("LIMIT 1"));
            if(me==null || me.getStatus()==null || me.getStatus()>1 || (sending && me.getStatus()!=0)) throw new IllegalArgumentException("无群聊访问权限或已被禁言");
            for(ChatGroupUser member:members.list(new QueryWrapper<ChatGroupUser>().eq("group_id",groupId).in("status",0,1))) recipients.add(member.getUid());
            return recipients;
        }
        if("circleChat".equals(type) && count("SELECT COUNT(*) FROM w_chat_circle WHERE id=?",groupId)==0) throw new IllegalArgumentException("圈子不存在");
        String key="circleChat".equals(type)?com.ruoyi.mixun.chat.constant.RedisKeys.CIRCLE_ID_USER_ID_MAP:com.ruoyi.mixun.chat.constant.RedisKeys.NEARBY_ID_USER_ID_MAP;
        Object value=redis.getMap(key).get(String.valueOf(groupId));
        if(value instanceof Collection<?> collection) for(Object uid:collection) {
            try {recipients.add(Long.valueOf(uid.toString()));} catch(NumberFormatException ignored) { /* 非法缓存成员不会被当作接收人 */ }
        }
        if(!recipients.contains(sender)) throw new IllegalArgumentException("请先进入对应聊天室");
        recipients.removeIf(uid->uid!=sender && blocked(uid,sender));
        return recipients;
    }

    /** 重试投递时再次核对成员、屏蔽关系，避免退出/移出后继续收到私密消息。 */
    public boolean canReceive(long uid,JSONObject envelope) {
        long sender=envelope.getLongValue("uid");String type=envelope.getString("type");
        try {
            if("privateChat".equals(type)) return (uid==sender || Objects.equals(uid,envelope.getLong("toUid"))) && !blocked(uid,sender);
            return ("groupChat".equals(type) || !blocked(uid,sender)) && recipients(uid,type,null,envelope.getLong("groupId"),false).contains(uid);
        } catch(IllegalArgumentException ex) {return false;}
    }
    private boolean blocked(long recipient,long sender) {
        return recipient!=sender && count("SELECT COUNT(*) FROM w_chat_user_blacklist WHERE uid=? AND related_uid=? AND status=0",recipient,sender)>0;
    }
    private int nearbyLocal(long sender,long groupId) {
        Object value=redis.getMapCache(com.ruoyi.mixun.common.constant.RedisKeys.USER_LONGLATITUDE_MAP).get(sender);
        NearbyRoomLocator locator=nearbyLocator.getIfAvailable();
        if(locator==null) throw new IllegalArgumentException("附近房间位置换算尚未配置");
        if(value==null) throw new IllegalArgumentException("请先上报当前位置再发送附近消息");
        String[] coordinates=value.toString().split(",");
        if(coordinates.length!=2) throw new IllegalArgumentException("定位信息无效，请重新定位");
        return locator.roomId(Double.parseDouble(coordinates[1]),Double.parseDouble(coordinates[0]))==groupId?1:0;
    }
    private JSONObject publicProfile(long uid) {
        Userinfo profile=profiles.selectByUid(uid);JSONObject result=new JSONObject();result.put("uid",uid);
        if(profile!=null){result.put("nickname",profile.getNickname());result.put("icon",profile.getIcon());}
        return result;
    }
    private JSONObject quote(long sender,JSONObject current) {
        JSONObject result=new JSONObject();String quoteId=current.getString("quoteMsgId");
        if("groupChat".equals(current.getString("type"))) {
            ChatGroupMessage quote=groupMessages.getOne(new QueryWrapper<ChatGroupMessage>().eq("msg_id",quoteId).eq("group_id",current.getLong("groupId")).last("LIMIT 1"));
            if(quote==null) throw new IllegalArgumentException("引用消息不属于当前群聊");
            result.put("msgId",quoteId);result.put("msgType",quote.getMsgType());result.put("msgContent",quote.getMsgContent());result.put("userinfo",publicProfile(quote.getFromUid()));
        } else {
            QueryWrapper<MessageSync> query=new QueryWrapper<MessageSync>().eq("msg_id",quoteId).eq("chat_type",current.getInteger("chatType"));
            if("privateChat".equals(current.getString("type"))) query.and(q->q.eq("from_uid",sender).eq("to_uid",current.getLong("toUid")).or().eq("from_uid",current.getLong("toUid")).eq("to_uid",sender));
            else query.eq("group_id",current.getLong("groupId"));
            MessageSync quote=messages.getOne(query.last("LIMIT 1"));
            if(quote==null) throw new IllegalArgumentException("引用消息不属于当前会话");
            result.put("msgId",quoteId);result.put("msgType",quote.getMsgType());result.put("msgContent",quote.getMsgContent());result.put("userinfo",publicProfile(quote.getFromUid()));
        }
        return result;
    }
    private void touchConversation(long uid,Long related,Long groupId) {
        QueryWrapper<ChatUserList> query=new QueryWrapper<ChatUserList>().eq("uid",uid);
        if(related!=null) query.eq("related_uid",related);else query.eq("group_id",groupId);
        ChatUserList row=conversations.getOne(query.last("LIMIT 1"));
        if(row==null){row=new ChatUserList();row.setUid(uid);row.setRelatedUid(related);row.setGroupId(groupId);}
        row.setStatus(0);row.setUpdateTime(new Date());
        if(!conversations.saveOrUpdate(row)) throw new IllegalStateException("会话列表更新失败");
    }
    private void incrementGroupUnread(long uid,long groupId) {
        int updated=jdbc.update("UPDATE w_user_remark_group SET unread=COALESCE(unread,0)+1,update_time=CURRENT_TIMESTAMP WHERE uid=? AND group_id=?",uid,groupId);
        if(updated==0) jdbc.update("INSERT INTO w_user_remark_group (uid,group_id,unread,create_time,update_time) VALUES (?,?,1,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)",uid,groupId);
    }
    private long count(String sql,Object...args){Long result=jdbc.queryForObject(sql,Long.class,args);return result==null?0:result;}
    private static Double coordinate(JSONObject input,String field,int limit) {
        String value=input.getString(field);if(value==null || value.isBlank())return null;
        double number=Double.parseDouble(value);if(!Double.isFinite(number)||Math.abs(number)>limit)throw new IllegalArgumentException("经纬度不合法");return number;
    }
    private static String hash(String value) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    }
}
