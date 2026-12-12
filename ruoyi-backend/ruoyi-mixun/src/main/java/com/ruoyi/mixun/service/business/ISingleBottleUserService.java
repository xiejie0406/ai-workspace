package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.SingleBottleUser;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
public interface ISingleBottleUserService extends IService<SingleBottleUser> {

    public List<SingleBottleUser> searchUserList(SingleBottleUser userinfo, List<Long> excludeUidList);

    SingleBottleUser selectByUid(Long targetUid);

    boolean updateUserinfoByUid(SingleBottleUser singleBottleUser);
}
