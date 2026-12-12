package com.ruoyi.mixun.admin.service.business.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.admin.service.business.IAppDictionaryService;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.AppDictionary;
import com.ruoyi.mixun.mapper.AppDictionaryMapper;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Date;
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
@Service("com.ruoyi.mixun.admin.service.business.impl.AppDictionaryServiceImpl")
public class AppDictionaryServiceImpl extends ServiceImpl<AppDictionaryMapper, AppDictionary> implements IAppDictionaryService {

    public static final String REDIS_KEY = RedisKeys.APP_DICTIONARY;

    @Autowired
    private AppDictionaryMapper appDictionaryMapper;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;


    /**
     * 查询平台字典配置
     *
     * @param id 平台字典配置ID
     * @return 平台字典配置
     */
    @Override
    public AppDictionary selectAppDictionaryById(Long id) {
        return appDictionaryMapper.selectAppDictionaryById(id);
    }

    /**
     * 查询平台字典配置列表
     *
     * @param appDictionary 平台字典配置
     * @return 平台字典配置
     */
    @Override
    public List<AppDictionary> selectAppDictionaryList(AppDictionary appDictionary) {
        return appDictionaryMapper.selectAppDictionaryList(appDictionary);
    }

    /**
     * 新增平台字典配置
     *
     * @param appDictionary 平台字典配置
     * @return 结果
     */
    @Override
    public int insertAppDictionary(AppDictionary appDictionary) {
        Date now = DateUtils.getNowDate();
        appDictionary.setCreateTime(now);
        appDictionary.setUpdateTime(now);
        int i = appDictionaryMapper.insertAppDictionary(appDictionary);
        refreshCache();
        return i;
    }

    /**
     * 修改平台字典配置
     *
     * @param appDictionary 平台字典配置
     * @return 结果
     */
    @Override
    public int updateAppDictionary(AppDictionary appDictionary) {
        int i = appDictionaryMapper.updateAppDictionary(appDictionary);
        refreshCache();
        return i;
    }


    /**
     * 批量删除平台字典配置
     *
     * @param ids 需要删除的平台字典配置ID
     * @return 结果
     */
    @Override
    public int deleteAppDictionaryByIds(Long[] ids) {
        int i = appDictionaryMapper.deleteAppDictionaryByIds(ids);
        refreshCache();
        return i;
    }

    /**
     * 删除平台字典配置信息
     *
     * @param id 平台字典配置ID
     * @return 结果
     */
    @Override
    public int deleteAppDictionaryById(Long id) {
        int i = appDictionaryMapper.deleteAppDictionaryById(id);
        refreshCache();
        return i;
    }

    @Override
    public void refreshCache() {
        AppDictionary appDictionary = new AppDictionary();
        List<AppDictionary> list = selectAppDictionaryList(appDictionary);
        if (CollectionUtils.isEmpty(list)) {
            return;
        }
        //缓存没有则初始化缓存
        Map<String, String> dictionaryMap = list.stream()
                .collect(Collectors.toMap(key -> AppDictionary.getAppDictKey(key.getItemGroup(), key.getItemKey()), value -> JSONObject.toJSONString(value)));

        redisTemplate.delete(REDIS_KEY);
        redisTemplate.opsForHash().putAll(REDIS_KEY, dictionaryMap);
    }

    @Override
    public AppDictionary getAppDictionaryItemByKey(String itemGroup, String itemKey) {
        AppDictionary appDictionary = new AppDictionary();
        appDictionary.setItemGroup(itemGroup);
        appDictionary.setItemKey(itemKey);
        LambdaQueryWrapper<AppDictionary> lambda = new QueryWrapper<AppDictionary>().lambda();
        lambda.eq(AppDictionary::getItemGroup, itemGroup);
        lambda.eq(AppDictionary::getItemKey, itemKey);
        List<AppDictionary> appDictionaries = list(lambda);
        if (CollectionUtils.isNotEmpty(appDictionaries)) {
            return appDictionaries.get(0);
        }
        return null;
    }

}
