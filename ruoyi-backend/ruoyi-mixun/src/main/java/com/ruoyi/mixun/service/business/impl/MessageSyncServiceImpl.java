package com.ruoyi.mixun.service.business.impl;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.conditions.query.QueryChainWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.common.Common;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.MessageSync;
import com.ruoyi.mixun.mapper.ChatGroupUserMapper;
import com.ruoyi.mixun.mapper.MessageSyncMapper;
import com.ruoyi.mixun.service.business.IMessageSyncService;
import com.ruoyi.mixun.vo.business.SearchGroupMessagesParam;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

/**
 * 用户聊天消息Service业务层处理
 *
 * @author meiguang
 * @date 2021-08-11
 */
@Slf4j
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.MessageSyncServiceImpl")
public class MessageSyncServiceImpl extends ServiceImpl<MessageSyncMapper, MessageSync> implements IMessageSyncService {

    public static final String RONGCLOUD_MSG_INDEX_HTML = "http://rongyun-callback.17yuliao.com/rongcloud_msg/index.html";
    @Autowired
    private MessageSyncMapper messageSyncMapper;

    @Autowired
    private ChatGroupUserMapper chatGroupUserMapper;


    public MessageSync getByMsgId(String msgId) {
        LambdaQueryWrapper<MessageSync> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(MessageSync::getMsgId, msgId);
        return super.getOne(queryWrapper);
    }

    /**
     * 互相私聊消息
     * @param messageSync
     * @param page
     * @param size
     * @return
     */
    @Override
    public List<MessageSync> getPagePrivateChat(MessageSync messageSync, Integer page, Integer size) {
        LambdaQueryChainWrapper<MessageSync> query = this.lambdaQuery();
        query.eq(Objects.nonNull(messageSync.getGroupId()), MessageSync::getGroupId, messageSync.getGroupId());
        query.nested(i -> {
            (i.eq(MessageSync::getFromUid, messageSync.getFromUid()).eq(MessageSync::getToUid, messageSync.getToUid()))
                    .or(x-> x.eq(MessageSync::getFromUid, messageSync.getToUid()).eq(MessageSync::getToUid, messageSync.getFromUid()));
        });
        query.eq(Objects.nonNull(messageSync.getMsgType()), MessageSync::getMsgType, messageSync.getMsgType());
        query.ge(Objects.nonNull(messageSync.getLikeNum()), MessageSync::getLikeNum, messageSync.getLikeNum());
        query.orderByDesc(MessageSync::getId);
        return query.page(new Page<>(page, size)).getRecords();
    }

    /**
     * 获取私聊未读消息
     * @param messageSync
     * @param page
     * @param size
     * @return
     */
    @Override
    public List<MessageSync> getUnreadPrivateMsgPage(MessageSync messageSync, Integer page, Integer size) {
        LambdaQueryChainWrapper<MessageSync> query = this.lambdaQuery();
        query.eq(Objects.nonNull(messageSync.getToUid()),MessageSync::getToUid,messageSync.getToUid());
        query.eq(MessageSync::getIsUnread,1);
        log.info("Unread message count getUnreadPrivateMsgPage 在MessageSyncServiceImpl文件");
        return query.page(new Page<>(page,size)).getRecords();
    }

    @Override
    public List<MessageSync> getPage(MessageSync messageSync, Integer page, Integer size) {
//        非空判断
        Double longitude = Objects.nonNull(messageSync.getLongitude()) ? messageSync.getLongitude() : 0;
        Double latitude = Objects.nonNull(messageSync.getLatitude()) ? messageSync.getLatitude() : 0;
//        String distanceSort = "ST_Distance_Sphere( point(longitude, latitude), point(" + longitude + ", " + latitude + ") )";

        QueryChainWrapper<MessageSync> query = this.query();
        query.select("*" /*+ distanceSort + " as distanceSort"*/);
//        等于组id、发送人、接收人、聊天类型、消息类型、点赞数大于1
        query.eq(Objects.nonNull(messageSync.getGroupId()), "group_id", messageSync.getGroupId());
        query.eq(Objects.nonNull(messageSync.getFromUid()), "from_uid", messageSync.getFromUid());
        query.eq(Objects.nonNull(messageSync.getToUid()), "to_uid", messageSync.getToUid());
        query.eq(Objects.nonNull(messageSync.getChatType()), "chat_type", messageSync.getChatType());
        query.eq(Objects.nonNull(messageSync.getMsgType()), "msg_type", messageSync.getMsgType());
        query.ge(Objects.nonNull(messageSync.getLikeNum()), "like_num", messageSync.getLikeNum());
        query.orderByDesc("like_num");
        Integer likeNum = messageSync.getLikeNum();
//        likeNum？？
        if (Objects.isNull(likeNum)) {
            Date date = new Date();
            Date date24 = DateUtils.addHours(date, -24);
            query.ge("msg_time", date24);
        }
//        query.le(Objects.nonNull(messageSync.getLongitude()), distanceSort, 15000);
        query.orderByDesc("id");
        return query.page(new Page<>(page, size)).getRecords();
    }

    /**
     * 查询用户聊天消息
     *
     * @param id 用户聊天消息ID
     * @return 用户聊天消息
     */
    @Override
    public MessageSync selectMessageSyncById(Integer id) {
        return messageSyncMapper.selectMessageSyncById(id);
    }

    /**
     * 查询用户聊天消息列表
     *
     * @param messageSync 用户聊天消息
     * @return 用户聊天消息
     */
    @Override
    public List<MessageSync> selectMessageSyncList(MessageSync messageSync) {
        return messageSyncMapper.selectMessageSyncList(messageSync);
    }


    /**
     * 新增用户聊天消息
     *
     * @param messageSync 用户聊天消息
     * @return 结果
     */
    @Override
    public int insertMessageSync(MessageSync messageSync) {
        messageSync.setCreateTime(DateUtils.getNowDate());
        return messageSyncMapper.insertMessageSync(messageSync);
    }

    /**
     * 修改用户聊天消息
     *
     * @param messageSync 用户聊天消息
     * @return 结果
     */
    @Override
    public int updateMessageSync(MessageSync messageSync) {
        return messageSyncMapper.updateMessageSync(messageSync);
    }

    /**
     * 批量删除用户聊天消息
     *
     * @param ids 需要删除的用户聊天消息ID
     * @return 结果
     */
    @Override
    public int deleteMessageSyncByIds(Integer[] ids) {
        return messageSyncMapper.deleteMessageSyncByIds(ids);
    }

    /**
     * 删除用户聊天消息信息
     *
     * @param id 用户聊天消息ID
     * @return 结果
     */
    @Override
    public int deleteMessageSyncById(Integer id) {
        return messageSyncMapper.deleteMessageSyncById(id);
    }


    @Override
    public String getRongCloud(String rongCloudId) {
        try {
            long timestamp = DateUtils.getNowDate().getTime() / 1000;
            String nonce = "abcd";
            String sign = Common.sha1("1bd9175fc06210e9bb3ed94519fccf96" + timestamp + nonce);
            Map<String, Object> body = new HashMap<>();
            body.put("id", "records-" + rongCloudId);
            body.put("from_uid", "");
            body.put("to_uid", "");
            body.put("show_chat_up", 1);
            body.put("page", 1);
            body.put("limit", 1);
            HttpRequest post = HttpUtil.createPost(RONGCLOUD_MSG_INDEX_HTML);
            HashMap<String, String> headers = new HashMap<>();
            headers.put("timestamp", String.valueOf(timestamp));
            headers.put("nonce", nonce);
            headers.put("sign", sign);
            post.addHeaders(headers);
            post.body(JSONUtil.toJsonStr(body));
            String res = post.execute().body();
            JSONArray objects = JSON.parseArray(res);
            JSONObject object = objects.getObject(0, JSONObject.class);
            Object content = object.get("content");
            return StringUtils.substringBetween(content.toString(), "[", "]");
        } catch (Exception e) {
            log.error("获取聊天视频失败：" + e);
            return "";
        }
    }

    @Override
    public int deleteHighMessage(String id) {
//        // 权限检查
//        QueryWrapper<ChatGroupUser> groupUserQueryWrapper = new QueryWrapper<>();
//        groupUserQueryWrapper.eq("uid", uidBy);
//        groupUserQueryWrapper.eq("group_id", param.getGroupId());
//        ChatGroupUser chatGroupUser = chatGroupUserMapper.selectOne(groupUserQueryWrapper);
//        if (chatGroupUser == null || chatGroupUser.getRole() == 0) {
//            return 0; // 没有权限或者用户不存在，直接返回
//        }
        // 删除消息
        return messageSyncMapper.deleteById(id);
    }

    @Override
    public List<MessageSync> searchGroupMessages(Long uidBy, SearchGroupMessagesParam param) {
        Long groupId = param.getGroupId();
        //        搜类型：1日期  2群成员  3图片、视频查找
        if (param.getSearchType() == 1) {
            // 根据日期搜索消息
            Date time = param.getTime();
            LocalDate localDate = time.toInstant().atZone(ZoneId.systemDefault()).toLocalDate(); // 将 Date 转换为 LocalDate
            LocalDateTime dateTime = localDate.atStartOfDay();
            QueryWrapper<MessageSync> messageSyncQueryWrapper = new QueryWrapper<>();
            messageSyncQueryWrapper.eq("group_id", groupId);
            messageSyncQueryWrapper.le("create_time", dateTime.plusDays(1));
            messageSyncQueryWrapper.ge("create_time", dateTime);
            return messageSyncMapper.selectList(messageSyncQueryWrapper);

        } else if (param.getSearchType() == 2) {
            // 根据群成员搜索消息
            QueryWrapper<MessageSync> messageSyncQueryWrapper = new QueryWrapper<>();
            messageSyncQueryWrapper.eq("group_id", groupId);
            messageSyncQueryWrapper.eq("from_uid", param.getUid());
            return messageSyncMapper.selectList(messageSyncQueryWrapper);

        } else if (param.getSearchType() == 3) {
            // 根据图片、视频查找消息
            QueryWrapper<MessageSync> messageSyncQueryWrapper = new QueryWrapper<>();
            messageSyncQueryWrapper.eq("group_id", groupId)
                    .like("msg_content", "data%");

            return messageSyncMapper.selectList(messageSyncQueryWrapper);
        } else {
            // 其他情况返回空列表
            return Collections.emptyList();
        }
    }

}
