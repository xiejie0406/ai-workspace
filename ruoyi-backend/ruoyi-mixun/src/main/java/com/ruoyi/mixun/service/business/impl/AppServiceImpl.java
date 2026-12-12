package com.ruoyi.mixun.service.business.impl;

import com.alibaba.fastjson.JSONObject;
import com.aliyun.oss.common.auth.HmacSHA1Signature;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.google.common.base.Splitter;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.dto.AppUpdateInfoDTO;
import com.ruoyi.mixun.mapper.AppUpdateFileMapper;
import com.ruoyi.mixun.mapper.AppUpdateMapper;
import com.ruoyi.mixun.service.business.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RedissonClient;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.AppServiceImpl")
@Slf4j
public class AppServiceImpl implements AppService {

    @Autowired
    private AppUpdateMapper appUpdateMapper;
    @Autowired
    private AppUpdateFileMapper appUpdateFileMapper;
    @Autowired
    private IAppDictionaryService appDictionaryService;
    @Autowired
    private MiniAppInfoDao miniAppInfoDao;
//    @Autowired
//    private AppInfoService appInfoService;

//    @Value("${oss.key}")
//    private String ossKey;
//    @Value("${oss.secret}")
//    private String ossSecret;

    @Override
    public AppUpdateInfoDTO checkUpdate(Integer versionCode, CommonParam commonParam) {
        if (log.isInfoEnabled()) {
            log.info("versionCode: {}, commonParam: {}", versionCode, commonParam);
        }

        // 审核包不升级
        if (commonParam != null && StringUtils.isNotEmpty(commonParam.getVer())
                && commonParam.getVer().endsWith("a")) {
            return convertFor(null);
        }

        AppUpdateInfo appUpdateInfo = appUpdateMapper.checkUpdate(versionCode, commonParam.getCh());
        return convertFor(appUpdateInfo);
    }

    @Override
    public AppUpdateInfoDTO checkUpdateNew(Integer versionCode, CommonParam commonParam, Long myUid) {
        if (log.isInfoEnabled()) {
            log.info("versionCode: {}, commonParam: {}", versionCode, commonParam);
        }

        if (commonParam == null) { // 公参为空的，不升级
            return convertFor(null);
        }
        if (StringUtils.isNotEmpty(commonParam.getVer()) && commonParam.getVer().endsWith("a")) { // 审核包不升级
            return convertFor(null);
        }

        Long appId = 1L;
        MiniAppInfo appInfo = null;
        if (StringUtils.isNotBlank(commonParam.getPkg())) {
            appInfo = miniAppInfoDao.getMiniAppInfo(commonParam.getMiniAppId(), commonParam.getPlatType());
            appId = appInfo.getId();
        }
        if (appInfo == null) {
            return convertFor(null);
        }
        log.info("checkUpdateNew ==> appId: {}", appId);

        //
        QueryWrapper<AppUpdate> wrapper = Wrappers.query();
        wrapper.eq("app_id", appId)
                .gt("version_code", versionCode)
                .last("LIMIT 1");
        AppUpdate appUpdate = appUpdateMapper.selectOne(wrapper);
        if (appUpdate == null) {
            return convertFor(null);
        }

        AppUpdateInfoDTO appUpdateInfoDTO = new AppUpdateInfoDTO();
        appUpdateInfoDTO.setNeedUpdate(true);
        appUpdateInfoDTO.setDownloadUrl(appUpdate.getDownloadUrl());
        appUpdateInfoDTO.setIsForced(appUpdate.getIsForced());
        appUpdateInfoDTO.setReleaseDesc(appUpdate.getReleaseDesc());
        appUpdateInfoDTO.setReleaseTime(appUpdate.getReleaseTime());
        appUpdateInfoDTO.setVersionCode(appUpdate.getVersionCode());
        appUpdateInfoDTO.setVersionName(appUpdate.getVersionName());

        //
        QueryWrapper<AppUpdateFile> queryWrapper = Wrappers.query();
        queryWrapper.eq("app_id", appId)
                .gt("version_code", versionCode)
                .eq("ch", commonParam.getCh())
                .eq("enabled", true);

        AppUpdateFile appUpdateFile = appUpdateFileMapper.selectOne(queryWrapper);
        if (appUpdateFile != null) {
            appUpdateInfoDTO.setDownloadUrl(appUpdateFile.getDownloadUrl());
            log.info("checkUpdateNew ==> 存在渠道[{}]升级数据，替换downloadUrl: {}", commonParam.getCh(),
                    appUpdateFile.getDownloadUrl());
        }

        log.info("checkUpdateNew ==> appUpdateInfoDTO: {}", appUpdateInfoDTO);

        return appUpdateInfoDTO;
    }

    @Override
    public Map<String, String> listAppDictionaryItems() {
        Map<String, AppDictionary> dictionaryMap = appDictionaryService.selectMap();
        if (MapUtils.isEmpty(dictionaryMap)) {
            return Collections.emptyMap();
        }
        return dictionaryMap.values().stream().filter(f -> f.getType() == 1)
                .collect(Collectors.toMap(AppDictionary::getItemKey, AppDictionary::getItemValue, (a, b) -> a));
    }

    @Override
    public Map<String, String> listAppDictionaryItemsByGroup(String itemGroup) {
        if (log.isInfoEnabled()) {
            log.info("itemGroup: {}", itemGroup);
        }
        Map<String, AppDictionary> dictionaryMap = appDictionaryService.selectMap();
        if (MapUtils.isEmpty(dictionaryMap)) {
            return Collections.emptyMap();
        }
        return dictionaryMap.values().stream().filter(f -> itemGroup.equals(f.getItemGroup()))
                .collect(Collectors.toMap(AppDictionary::getItemKey, AppDictionary::getItemValue, (a, b) -> a));
    }

    @Override
    public Map<String, String> listAppDictionaryItemsByGroup(String itemGroup, String... itemKeys) {
        if (log.isInfoEnabled()) {
            log.info("itemGroup: {}, itemKeys: {}", itemGroup, itemKeys);
        }
        Map<String, AppDictionary> dictionaryMap = appDictionaryService.selectMap();
        if (MapUtils.isEmpty(dictionaryMap)) {
            return Collections.emptyMap();
        }
        ArrayList<String> list = Lists.newArrayList(itemKeys);
        return dictionaryMap.values().stream().filter(f -> itemGroup.equals(f.getItemGroup())).filter(ff -> list.contains(ff.getItemKey()))
                .collect(Collectors.toMap(AppDictionary::getItemKey, AppDictionary::getItemValue, (a, b) -> a));
    }


    @Override
    public String getAppDictionaryItemByKey(String itemGroup, String itemKey) {
        if (log.isInfoEnabled()) {
            log.info("itemGroup: {}, itemKey: {}", itemGroup, itemKey);
        }
        AppDictionary appDictionary = appDictionaryService.getAppDictionaryItemByKey(itemGroup, itemKey);
        if (appDictionary == null) {
            return null;
        }
        return appDictionary.getItemValue();
    }

//    @Override
//    public String getOssSignature(String content) {
//        if (log.isInfoEnabled()) {
//            log.info("content: {}", content);
//        }
//        HmacSHA1Signature sha = new HmacSHA1Signature();
//        return "OSS " + ossKey + ":" + sha.computeSignature(ossSecret, content).trim();
//    }


    private AppUpdateInfoDTO convertFor(AppUpdateInfo appUpdateInfo) {
        AppUpdateInfoDTO appUpdateInfoDTO = new AppUpdateInfoDTO();
        if (appUpdateInfo == null) {
            appUpdateInfoDTO.setNeedUpdate(false);
        } else {
            appUpdateInfoDTO.setNeedUpdate(true);
            BeanUtils.copyProperties(appUpdateInfo, appUpdateInfoDTO);
        }
        return appUpdateInfoDTO;
    }

    public Boolean isSpecialChannel(CommonParam commonParam) {
        if (commonParam != null && StringUtils.isNotBlank(commonParam.getCh())) {
            // 特殊渠道注册的，不赠送钻石
            String filterChannelStr = getAppDictionaryItemByKey("balanceInit",
                    "rechargeDiamondChannelFilter");
            if (StringUtils.isNotBlank(filterChannelStr)) {
                Iterable<String> iter = Splitter.on(",").omitEmptyStrings().split(filterChannelStr);
                Set<String> filterChannels = Sets.newHashSet();
                for (String ch : iter) {
                    filterChannels.add(ch);
                }
                // 如果是过滤的渠道，不用发钻
                return filterChannels.contains(commonParam.getCh());
            }
        }
        return false;
    }


    @Override
    public Long getPayGapLimit() {
        Long gap = 120L;
        String payGapConfigStr = getAppDictionaryItemByKey("pay", "payGap");
        if (StringUtils.isNotBlank(payGapConfigStr) && StringUtils.isNumeric(payGapConfigStr)) {
            gap = Long.parseLong(payGapConfigStr);
        }
        return gap;
    }


    @Override
    public Boolean isLowerThanLowestAvailableVersion(String ver) {
        if (StringUtils.isBlank(ver)) {
            return true;
        }

        String lowestAvailableVersion = getLowestAvailableVersion();
        if (StringUtils.isNotBlank(lowestAvailableVersion)) {
            return StringUtils.compareIgnoreCase(ver, lowestAvailableVersion) < 0;
        }
        return false;
    }


    @Override
    public String getLowestAvailableVersion() {
        String lowestAvailableVersion = "0.0.0";
        lowestAvailableVersion = getAppDictionaryItemByKey("env", "lowestAvailableVersion");
        return lowestAvailableVersion;
    }

    /**
     * 获取配置-转为json
     *
     * @return
     */
    @Override
    public JSONObject getJsonValue(String group, String key) {
        String json = getAppDictionaryItemByKey(group, key);
        if (StringUtils.isBlank(json)) {
            return null;
        }

        return JSONObject.parseObject(json);
    }
}
