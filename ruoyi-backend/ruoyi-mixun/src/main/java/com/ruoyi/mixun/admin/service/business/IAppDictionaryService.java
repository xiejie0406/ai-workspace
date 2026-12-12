package com.ruoyi.mixun.admin.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.AppDictionary;

import java.util.List;

/**
 * 平台字典配置Service接口
 *
 * @author meiguang
 * @date 2021-08-03
 */
public interface IAppDictionaryService extends IService<AppDictionary> {
    /**
     * 查询平台字典配置
     *
     * @param id 平台字典配置ID
     * @return 平台字典配置
     */
    public AppDictionary selectAppDictionaryById(Long id);

    /**
     * 查询平台字典配置列表
     *
     * @param appDictionary 平台字典配置
     * @return 平台字典配置集合
     */
    public List<AppDictionary> selectAppDictionaryList(AppDictionary appDictionary);

    /**
     * 新增平台字典配置
     *
     * @param appDictionary 平台字典配置
     * @return 结果
     */
    public int insertAppDictionary(AppDictionary appDictionary);

    /**
     * 修改平台字典配置
     *
     * @param appDictionary 平台字典配置
     * @return 结果
     */
    public int updateAppDictionary(AppDictionary appDictionary);

    /**
     * 批量删除平台字典配置
     *
     * @param ids 需要删除的平台字典配置ID
     * @return 结果
     */
    public int deleteAppDictionaryByIds(Long[] ids);

    /**
     * 删除平台字典配置信息
     *
     * @param id 平台字典配置ID
     * @return 结果
     */
    public int deleteAppDictionaryById(Long id);

    /**
     * 刷新缓存
     */
    public void refreshCache();

    AppDictionary getAppDictionaryItemByKey(String itemGroup, String itemKey);
}
