package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.ChatGroupMessage;
import com.ruoyi.mixun.vo.business.ChatGroupMsgPageParam1;
import com.ruoyi.mixun.vo.business.SearchGroupMessagesParam;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
public interface IChatGroupMessageService extends IService<ChatGroupMessage> {

    List<ChatGroupMessage> getPage(ChatGroupMsgPageParam1 param);

    List<ChatGroupMessage> searchGroupMessages(Long uidBy, SearchGroupMessagesParam param);
}
