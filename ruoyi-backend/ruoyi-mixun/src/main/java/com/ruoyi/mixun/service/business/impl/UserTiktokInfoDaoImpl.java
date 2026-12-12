package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.UserTiktokInfo;
import com.ruoyi.mixun.mapper.UserTiktokInfoMapper;
import com.ruoyi.mixun.service.business.UserTiktokInfoDao;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 抖音授权登录数据 服务实现类
 * </p>
 *
 * @author
 * @since 2022-08-17
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.UserTiktokInfoDaoImpl")
public class UserTiktokInfoDaoImpl extends ServiceImpl<UserTiktokInfoMapper, UserTiktokInfo> implements UserTiktokInfoDao {

    @Override
    public String getUserOpenId(Long uid) {
        UserTiktokInfo userTiktokInfo = lambdaQuery().select(UserTiktokInfo::getOpenId).eq(UserTiktokInfo::getUid, uid)
                .last("limit 1").one();
        return null == userTiktokInfo ? "" : userTiktokInfo.getOpenId();
    }
}
