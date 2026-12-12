package com.ruoyi.mixun.service.pay;

/**
 * @Author: 
 * @Description: com.ruoyi.mixun.shortmovieapi.service.pay
 * @Date: 2022/12/20 17:08
 */
public interface IOrderMonitorService {

    /**
     * 获得mchId
     *
     * @param miniAppId
     * @param platType
     * @return
     */
    String getMchId(String miniAppId, Integer platType);

    /**
     * 订单监控
     */
    void checkCallback();

}
