package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.AppDictionary;

import java.util.Map;

/**
 * 平台字典配置Service接口
 *
 * @author meiguang
 * @date 2021-08-03
 */
public interface IAppDictionaryService extends IService<AppDictionary> {

    Map<String, AppDictionary> selectMap();

    Map<String, AppDictionary> selectMap(String itemGroup, String itemKey);

    AppDictionary getAppDictionaryItemByKey(String itemGroup, String itemKey);

    public AppDictionary getByGroupKey(String itemGroup, String itemKey);
}
