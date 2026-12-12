package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.UserTiktokInfo;

/**
 * <p>
 * 抖音授权登录数据 服务类
 * </p>
 *
 * @author
 * @since 2022-08-17
 */
public interface UserTiktokInfoDao extends IService<UserTiktokInfo> {

    String getUserOpenId(Long uid);
}
