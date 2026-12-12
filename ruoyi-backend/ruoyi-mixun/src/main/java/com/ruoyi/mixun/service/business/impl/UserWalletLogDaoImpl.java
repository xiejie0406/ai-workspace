package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.common.constant.FundSource;
import com.ruoyi.mixun.model.UserWalletLog;
import com.ruoyi.mixun.mapper.UserWalletLogMapper;
import com.ruoyi.mixun.service.business.UserWalletLogDao;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 用户钱包流水 服务实现类
 * </p>
 *
 * @author sueyoung
 * @since 2022-08-20
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.UserWalletLogDaoImpl")
public class UserWalletLogDaoImpl extends ServiceImpl<UserWalletLogMapper, UserWalletLog> implements UserWalletLogDao {

    @Override
    public List<UserWalletLog> getWalletLogList(Long uid, Integer logType, Integer page, Integer size) {
        return this.lambdaQuery()
                .eq(UserWalletLog::getUid, uid)
//                .eq(UserWalletLog::getLogType, logType)
                .ne(UserWalletLog::getDetailType, FundSource.FREE_COIN_EXPIRED.getCode())
                .orderByDesc(UserWalletLog::getCreateAt)
                .page(new Page<>(page, size))
                .getRecords();
    }

}
