package com.ruoyi.mixun.admin.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.conditions.query.QueryChainWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.admin.service.business.IMessageSyncService;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.MessageSync;
import com.ruoyi.mixun.mapper.MessageSyncMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 用户聊天消息Service业务层处理
 *
 * @author meiguang
 * @date 2021-08-11
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.MessageSyncServiceImpl")
public class MessageSyncServiceImpl extends ServiceImpl<MessageSyncMapper, MessageSync> implements IMessageSyncService {

    public static final String RONGCLOUD_MSG_INDEX_HTML = "http://rongyun-callback.17yuliao.com/rongcloud_msg/index.html";
    @Autowired
    private MessageSyncMapper messageSyncMapper;


    public MessageSync getByMsgId(String msgId) {
        LambdaQueryWrapper<MessageSync> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(MessageSync::getMsgId, msgId);
        return super.getOne(queryWrapper);
    }

    public boolean removeMessageSyncByEntity(MessageSync messageSync) {
        return messageSyncMapper.deleteMessageSyncByEntity(messageSync) > 0;
    }

    /**
     * 互相私聊消息
     *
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
                    .or(x -> x.eq(MessageSync::getFromUid, messageSync.getToUid()).eq(MessageSync::getToUid, messageSync.getFromUid()));
        });
        query.eq(Objects.nonNull(messageSync.getMsgType()), MessageSync::getMsgType, messageSync.getMsgType());
        query.ge(Objects.nonNull(messageSync.getLikeNum()), MessageSync::getLikeNum, messageSync.getLikeNum());
        query.orderByDesc(MessageSync::getId);
        return query.page(new Page<>(page, size)).getRecords();
    }


    @Override
    public List<MessageSync> getPage(MessageSync messageSync, Integer page, Integer size) {
        Double longitude = Objects.nonNull(messageSync.getLongitude()) ? messageSync.getLongitude() : 0;
        Double latitude = Objects.nonNull(messageSync.getLatitude()) ? messageSync.getLatitude() : 0;

//        String distanceSort = "ST_Distance_Sphere( point(longitude, latitude), point(" + longitude + ", " + latitude + ") )";

        QueryChainWrapper<MessageSync> query = this.query();
        query.select("*" /*+ distanceSort + " as distanceSort"*/);
        query.eq(Objects.nonNull(messageSync.getGroupId()), "group_id", messageSync.getGroupId());
        query.eq(Objects.nonNull(messageSync.getFromUid()), "from_uid", messageSync.getFromUid());
        query.eq(Objects.nonNull(messageSync.getToUid()), "to_uid", messageSync.getToUid());
        query.eq(Objects.nonNull(messageSync.getChatType()), "chat_type", messageSync.getChatType());
        query.eq(Objects.nonNull(messageSync.getMsgType()), "msg_type", messageSync.getMsgType());
        query.ge(Objects.nonNull(messageSync.getLikeNum()), "like_num", messageSync.getLikeNum());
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


}
