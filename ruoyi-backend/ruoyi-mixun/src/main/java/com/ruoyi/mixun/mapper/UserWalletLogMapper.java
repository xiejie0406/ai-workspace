package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserWalletLog;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 用户钱包流水 Mapper 接口
 * </p>
 *
 * @author sueyoung
 * @since 2022-08-20
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Repository("com.ruoyi.mixun.mapper.UserWalletLogMapper")
public interface UserWalletLogMapper extends BaseMapper<UserWalletLog> {

}
