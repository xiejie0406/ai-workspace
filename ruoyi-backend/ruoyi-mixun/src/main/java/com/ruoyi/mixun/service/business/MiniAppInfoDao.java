package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.MiniAppInfo;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 小程序信息 服务类
 * </p>
 *
 * @author sueyoung
 * @since 2022-09-19
 */
public interface MiniAppInfoDao extends IService<MiniAppInfo> {

    MiniAppInfo getMiniAppInfo(String appId, Integer platType);

    Map<String, String> getAllMiniAppMap();

    List<String> getAllMiniAppId();

    List<MiniAppInfo> getMinAppByConfigId();

    Boolean getIosPayEnable(String miniAppId, Integer platType);

    /**
     * 查询大于该id的appId
     *
     * @param id
     * @return
     */
    List<String> getGeId(Long id);

    Boolean updateConfigId(String appId, Integer platType, Long id);

}
