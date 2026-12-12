package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.TiktokPayMchConfig;
import com.ruoyi.mixun.mapper.TiktokPayMchConfigMapper;
import com.ruoyi.mixun.service.business.TiktokPayMchConfigDao;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 抖音小程序担保支付配置 服务实现类
 * </p>
 *
 * @author
 * @since 2022-10-11
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.TiktokPayMchConfigDaoImpl")
public class TiktokPayMchConfigDaoImpl extends ServiceImpl<TiktokPayMchConfigMapper, TiktokPayMchConfig> implements TiktokPayMchConfigDao {

    private static final Integer OPEN = 1;

    @Override
    public TiktokPayMchConfig getTiktokPayMchConfig(String appId, String mchId) {
        return lambdaQuery().eq(TiktokPayMchConfig::getAppId, appId)
                .eq(TiktokPayMchConfig::getMchId, mchId)
                .one();
    }


    @Override
    public List<TiktokPayMchConfig> getNotInId(String appId, Long configId) {
        return lambdaQuery()
                .eq(TiktokPayMchConfig::getAppId, appId)
                .eq(TiktokPayMchConfig::getStatus, OPEN)
                .notIn(TiktokPayMchConfig::getId, configId)
                .list();
    }

    @Override
    public Boolean updateStatus(Long payConfigId, Integer status) {
        return lambdaUpdate()
                .set(TiktokPayMchConfig::getStatus, OPEN.equals(status))
                .eq(TiktokPayMchConfig::getId, payConfigId)
                .update();
    }
}
