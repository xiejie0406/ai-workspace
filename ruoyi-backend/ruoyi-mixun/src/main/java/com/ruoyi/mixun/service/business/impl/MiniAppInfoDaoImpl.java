package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.MiniAppInfo;
import com.ruoyi.mixun.mapper.MiniAppInfoMapper;
import com.ruoyi.mixun.service.business.MiniAppInfoDao;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 小程序信息 服务实现类
 * </p>
 *
 * @author sueyoung
 * @since 2022-09-19
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.MiniAppInfoDaoImpl")
public class MiniAppInfoDaoImpl extends ServiceImpl<MiniAppInfoMapper, MiniAppInfo> implements MiniAppInfoDao {

    @Override
    public MiniAppInfo getMiniAppInfo(String appId, Integer platType) {
        return lambdaQuery()
                .eq(MiniAppInfo::getAppId, appId)
                .eq(MiniAppInfo::getPlatType, platType)
                .one();
    }

    @Override
    public Map<String, String> getAllMiniAppMap() {
        List<MiniAppInfo> list = lambdaQuery().list();

        return list.stream().collect(Collectors.toMap(MiniAppInfo::getAppId, MiniAppInfo::getAppName));
    }

    @Override
    public List<String> getAllMiniAppId() {
        return this.lambdaQuery().list().stream().map(MiniAppInfo::getAppId).collect(Collectors.toList());
    }

    @Override
    public List<MiniAppInfo> getMinAppByConfigId() {
        return this.lambdaQuery().notIn(MiniAppInfo::getPayConfigId, 0).list();
    }


    @Override
    public Boolean getIosPayEnable(String miniAppId, Integer platType) {
        MiniAppInfo miniAppInfo = getMiniAppInfo(miniAppId, platType);
        return null == miniAppInfo ? false : miniAppInfo.getIosPayEnable();
    }

    @Override
    public List<String> getGeId(Long id) {
        return this.lambdaQuery().ge(MiniAppInfo::getId, id).list().stream().map(MiniAppInfo::getAppId).collect(Collectors.toList());
    }

    @Override
    public Boolean updateConfigId(String appId, Integer platType, Long id) {
        return this.lambdaUpdate()
                .set(MiniAppInfo::getPayConfigId, id)
                .eq(MiniAppInfo::getAppId, appId)
                .eq(MiniAppInfo::getPlatType, platType)
                .update();
    }


}
