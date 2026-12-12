package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.WxPayMchConfig;

import java.util.List;

/**
 * <p>
 * 微信支付商户配置 服务类
 * </p>
 *
 * @author sueyoung
 * @since 2022-09-19
 */
public interface WxPayMchConfigDao extends IService<WxPayMchConfig> {

    WxPayMchConfig getWxPayMchConfig(String appId, String mchId);


    List<WxPayMchConfig> getNotInId(String appId, Long configId);

    Boolean updateStatus(Long payConfigId, int status);
}
