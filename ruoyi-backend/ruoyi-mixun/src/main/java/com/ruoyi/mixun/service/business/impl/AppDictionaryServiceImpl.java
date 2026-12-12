package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.ChainWrappers;
import com.google.common.collect.Sets;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.model.AppDictionary;
import com.ruoyi.mixun.mapper.AppDictionaryMapper;
import com.ruoyi.mixun.service.business.IAppDictionaryService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.redisson.api.RBatch;
import org.redisson.api.RMap;
import org.redisson.api.RMapAsync;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 平台字典配置Service业务层处理
 *
 * @author meiguang
 * @date 2021-08-03
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.AppDictionaryServiceImpl")
public class AppDictionaryServiceImpl extends ServiceImpl<AppDictionaryMapper, AppDictionary> implements IAppDictionaryService {

    public static final String REDIS_KEY = RedisKeys.APP_DICTIONARY;

    @Autowired
    private RedissonClient redissonClient;


    @Override
    public Map<String, AppDictionary> selectMap() {
        Map<String, AppDictionary> readAllMap = getAppDictionaryMapByCache();
        if (MapUtils.isNotEmpty(readAllMap)) {
            //缓存有直接返回
            return readAllMap;
        }
        List<AppDictionary> list = list();
        if (CollectionUtils.isEmpty(list)) {
            return Collections.emptyMap();
        }
        //缓存没有则初始化缓存
        Map<String, AppDictionary> dictionaryMap = list.stream()
                .collect(Collectors.toMap(key -> AppDictionary.getAppDictKey(key.getItemGroup(), key.getItemKey()), value -> value));
        initCache(dictionaryMap);
        return dictionaryMap;
    }

    @Override
    public Map<String, AppDictionary> selectMap(String itemGroup, String itemKey) {
        Map<String, AppDictionary> readAllMap = getAppDictionaryMapByCache(itemGroup, itemKey);
        if (MapUtils.isNotEmpty(readAllMap)) {
            //缓存有直接返回
            return readAllMap;
        }
        List<AppDictionary> list = list();
        if (CollectionUtils.isEmpty(list)) {
            return Collections.emptyMap();
        }
        //缓存没有则初始化缓存
        Map<String, AppDictionary> dictionaryMap = list.stream()
                .collect(Collectors.toMap(key -> AppDictionary.getAppDictKey(key.getItemGroup(), key.getItemKey()), value -> value));
        initCache(dictionaryMap);
        return dictionaryMap;
    }

    private Map<String, AppDictionary> getAppDictionaryMapByCache() {
        RMap<String, AppDictionary> rMap = redissonClient.getMap(REDIS_KEY);
        Map<String, AppDictionary> readAllMap = rMap.readAllMap();
        return readAllMap;
    }

    private Map<String, AppDictionary> getAppDictionaryMapByCache(String itemGroup, String itemKey) {
        RMap<String, AppDictionary> rMap = redissonClient.getMap(REDIS_KEY);
        Map<String, AppDictionary> readAllMap = rMap.getAll(Sets.newHashSet(AppDictionary.getAppDictKey(itemGroup, itemKey)));
        return readAllMap;
    }

    private void initCache(Map<String, AppDictionary> dictionaryMap) {
        RBatch batch = redissonClient.createBatch();
        RMapAsync<Object, Object> map = batch.getMap(REDIS_KEY);
        map.deleteAsync();
        map.putAllAsync(dictionaryMap);
        batch.execute();
    }

    @Override
    public AppDictionary getAppDictionaryItemByKey(String itemGroup, String itemKey) {
        Map<String, AppDictionary> dictionaryMap = selectMap(itemGroup, itemKey);
        if (MapUtils.isEmpty(dictionaryMap)) {
            return null;
        }
        return dictionaryMap.get(AppDictionary.getAppDictKey(itemGroup, itemKey));
    }


    @Override
    public AppDictionary getByGroupKey(String itemGroup, String itemKey) {
        AppDictionary appDictionary = ChainWrappers.queryChain(baseMapper)
                .select("id", "item_value")
                .eq("item_group", itemGroup)
                .eq("item_key", itemKey)
                .one();
        return appDictionary;
    }

}
