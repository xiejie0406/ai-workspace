package com.ruoyi.mixun.service.business;

import com.alibaba.fastjson.JSONObject;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.dto.AppUpdateInfoDTO;

import java.util.Map;

public interface AppService {

    /**
     * 检测更新
     *
     * @param versionCode
     * @param commonParam
     * @return
     */
    AppUpdateInfoDTO checkUpdate(Integer versionCode, CommonParam commonParam);

    /**
     * 新的检测更新
     *
     * @param versionCode
     * @param commonParam
     * @return
     */
    AppUpdateInfoDTO checkUpdateNew(Integer versionCode, CommonParam commonParam, Long myUid);

    /**
     * 所有字典值
     *
     * @return
     */
    Map<String, String> listAppDictionaryItems();

    /**
     * 通过分组查询字典值
     *
     * @param itemGroup
     * @return
     */
    Map<String, String> listAppDictionaryItemsByGroup(String itemGroup);

    /**
     * 通过分组查询字典值
     *
     * @param itemGroup
     * @param itemKeys
     * @return
     */
    Map<String, String> listAppDictionaryItemsByGroup(String itemGroup, String... itemKeys);

    /**
     * 通过字典类型和key获取value
     *
     * @param itemGroup
     * @param itemKey
     * @return
     */
    String getAppDictionaryItemByKey(String itemGroup, String itemKey);

    /**
     * 获取oss签名
     *
     * @param content
     * @return
     */
//    String getOssSignature(String content);


    Boolean isSpecialChannel(CommonParam commonParam);

    Long getPayGapLimit();

    Boolean isLowerThanLowestAvailableVersion(String ver);

    String getLowestAvailableVersion();

    JSONObject getJsonValue(String group, String key);
}
