package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.WxPayMchConfig;
import com.ruoyi.mixun.mapper.WxPayMchConfigMapper;
import com.ruoyi.mixun.service.business.WxPayMchConfigDao;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 微信支付商户配置 服务实现类
 * </p>
 *
 * @author sueyoung
 * @since 2022-09-19
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.WxPayConfigDaoImpl")
public class WxPayConfigDaoImpl extends ServiceImpl<WxPayMchConfigMapper, WxPayMchConfig> implements WxPayMchConfigDao {

    private static final Integer OPEN = 1;

    @Override
    public WxPayMchConfig getWxPayMchConfig(String appId, String mchId) {
        return lambdaQuery().eq(WxPayMchConfig::getAppId, appId)
                .eq(WxPayMchConfig::getMchId, mchId)
                .one();
    }

    @Override
    public List<WxPayMchConfig> getNotInId(String appId, Long configId) {
        return lambdaQuery()
                .eq(WxPayMchConfig::getAppId, appId)
                .eq(WxPayMchConfig::getStatus, OPEN)
                .notIn(WxPayMchConfig::getId, configId)
                .list();
    }

    @Override
    public Boolean updateStatus(Long payConfigId, int status) {
        return lambdaUpdate()
                .set(WxPayMchConfig::getStatus, status)
                .eq(WxPayMchConfig::getId, payConfigId)
                .update();

    }

}
