package com.ruoyi.mixun.chat.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.chat.constant.FundSource;
import com.ruoyi.mixun.chat.domain.UserWalletLog;
import com.ruoyi.mixun.chat.mapper.UserWalletLogMapper;
import com.ruoyi.mixun.chat.service.UserWalletLogDao;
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
@Service("com.ruoyi.mixun.chat.service.impl.UserWalletLogDaoImpl")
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
