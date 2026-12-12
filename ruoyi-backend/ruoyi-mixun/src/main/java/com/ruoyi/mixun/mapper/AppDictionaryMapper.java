package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.AppDictionary;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 平台字典配置Mapper接口
 *
 * @author ruoyi
 * @date 2021-08-03
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Repository("com.ruoyi.mixun.mapper.AppDictionaryMapper")
public interface AppDictionaryMapper extends BaseMapper<AppDictionary> {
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
     * 删除平台字典配置
     *
     * @param id 平台字典配置ID
     * @return 结果
     */
    public int deleteAppDictionaryById(Long id);

    /**
     * 批量删除平台字典配置
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteAppDictionaryByIds(Long[] ids);
}
