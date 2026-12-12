package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.ChatGroupNotice;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
public interface IChatGroupNoticeService extends IService<ChatGroupNotice> {

    boolean JudgmentGroupAuthority(Long uidBy, Long groupId);
}
