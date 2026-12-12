package com.ruoyi.mixun.chat.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.chat.domain.UserWalletLog;

import java.util.List;

/**
 * <p>
 * 用户钱包流水 服务类
 * </p>
 *
 * @author sueyoung
 * @since 2022-08-20
 */
public interface UserWalletLogDao extends IService<UserWalletLog> {

    List<UserWalletLog> getWalletLogList(Long uid, Integer logType, Integer page, Integer size);
}
