package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.TiktokPayMchConfig;

import java.util.List;

/**
 * <p>
 * 抖音小程序担保支付配置 服务类
 * </p>
 *
 * @author
 * @since 2022-10-11
 */
public interface TiktokPayMchConfigDao extends IService<TiktokPayMchConfig> {

    TiktokPayMchConfig getTiktokPayMchConfig(String appId, String mchId);

    List<TiktokPayMchConfig> getNotInId(String appId, Long configId);

    Boolean updateStatus(Long payConfigId, Integer status);
}
