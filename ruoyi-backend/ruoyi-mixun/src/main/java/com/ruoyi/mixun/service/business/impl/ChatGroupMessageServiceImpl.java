package com.ruoyi.mixun.service.business.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.conditions.query.QueryChainWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.ChatGroupMessage;
import com.ruoyi.mixun.mapper.ChatGroupMessageMapper;
import com.ruoyi.mixun.service.business.IChatGroupMessageService;
import com.ruoyi.mixun.vo.business.ChatGroupMsgPageParam1;
import com.ruoyi.mixun.vo.business.SearchGroupMessagesParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.ChatGroupMessageServiceImpl")
public class ChatGroupMessageServiceImpl extends ServiceImpl<ChatGroupMessageMapper, ChatGroupMessage> implements IChatGroupMessageService {

    @Autowired
    private ChatGroupMessageMapper chatGroupMessageMapper ;
    @Override
    public List<ChatGroupMessage> getPage(ChatGroupMsgPageParam1 param) {
        Integer page = param.getPage();
        Integer size = param.getSize();
        Integer queryAll = param.getQueryAll();
        ChatGroupMessage chatGroupMessage = new ChatGroupMessage();
        BeanUtil.copyProperties(param, chatGroupMessage);

        QueryChainWrapper<ChatGroupMessage> query = this.query();
        query.select("*" /*+ distanceSort + " as distanceSort"*/);
//        等于组id、发送人、消息类型、点赞数大于1
        query.eq(Objects.nonNull(chatGroupMessage.getGroupId()), "group_id", chatGroupMessage.getGroupId());
        query.eq(Objects.nonNull(chatGroupMessage.getFromUid()), "from_uid", chatGroupMessage.getFromUid());
        query.eq(Objects.nonNull(chatGroupMessage.getMsgType()), "msg_type", chatGroupMessage.getMsgType());
        query.ge(Objects.nonNull(chatGroupMessage.getLikeNum()), "like_num", chatGroupMessage.getLikeNum());
//        query.orderByDesc("like_num");
//        Integer likeNum = chatGroupMessage.getLikeNum();

        if (Objects.isNull(queryAll)){
            Date date = new Date();
            Date date24 = DateUtils.addHours(date, -72);
            query.ge("msg_time", date24);
        }
//        query.le(Objects.nonNull(chatGroupMessage.getLongitude()), distanceSort, 15000);
        query.orderByDesc("msg_time");
        return query.page(new Page<>(page, size)).getRecords();
    }

    @Override
    public List<ChatGroupMessage> searchGroupMessages(Long uidBy, SearchGroupMessagesParam param) {
        Long groupId = param.getGroupId();
        //        搜类型：1日期  2群成员  3图片、视频查找
        if (param.getSearchType() == 1) {
            // 根据日期搜索消息
            Date time = param.getTime();
            LocalDate localDate = time.toInstant().atZone(ZoneId.systemDefault()).toLocalDate(); // 将 Date 转换为 LocalDate
            LocalDateTime dateTime = localDate.atStartOfDay();
            QueryWrapper<ChatGroupMessage> chatGroupMessageQueryWrapper = new QueryWrapper<>();
            chatGroupMessageQueryWrapper.eq("group_id", groupId);
            chatGroupMessageQueryWrapper.le("msg_time", dateTime.plusDays(1));
            chatGroupMessageQueryWrapper.ge("msg_time", dateTime);
            return chatGroupMessageMapper.selectList(chatGroupMessageQueryWrapper);

        } else if (param.getSearchType() == 2) {
            // 根据群成员搜索消息
            QueryWrapper<ChatGroupMessage> chatGroupMessageQueryWrapper = new QueryWrapper<>();
            chatGroupMessageQueryWrapper.eq("group_id", groupId);
            chatGroupMessageQueryWrapper.eq("from_uid", param.getUid());
            return chatGroupMessageMapper.selectList(chatGroupMessageQueryWrapper);

        } else if (param.getSearchType() == 3) {
            // 根据图片、视频查找消息
            QueryWrapper<ChatGroupMessage> chatGroupMessageQueryWrapper = new QueryWrapper<>();
            chatGroupMessageQueryWrapper.eq("group_id", groupId)
                    .like("msg_content", "data%");

            return chatGroupMessageMapper.selectList(chatGroupMessageQueryWrapper);
        } else {
            // 其他情况返回空列表
            return Collections.emptyList();
        }
    }
}
