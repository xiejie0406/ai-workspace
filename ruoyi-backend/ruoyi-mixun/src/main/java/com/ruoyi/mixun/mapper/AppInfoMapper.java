package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.AppInfo;

import java.util.List;

/**
 * app应用相关信息（包名、微信配置、支付配置、所有相关配置）Mapper接口
 *
 * @author ruoyi
 * @date 2021-08-04
 */
public interface AppInfoMapper extends BaseMapper<AppInfo> {
    /**
     * 查询app应用相关信息（包名、微信配置、支付配置、所有相关配置）
     *
     * @param id app应用相关信息（包名、微信配置、支付配置、所有相关配置）ID
     * @return app应用相关信息（包名、微信配置、支付配置、所有相关配置）
     */
    public AppInfo selectAppInfoById(Long id);

    /**
     * 查询app应用相关信息（包名、微信配置、支付配置、所有相关配置）列表
     *
     * @param appInfo app应用相关信息（包名、微信配置、支付配置、所有相关配置）
     * @return app应用相关信息（包名、微信配置、支付配置、所有相关配置）集合
     */
    public List<AppInfo> selectAppInfoList(AppInfo appInfo);


    /**
     * 新增app应用相关信息（包名、微信配置、支付配置、所有相关配置）
     *
     * @param appInfo app应用相关信息（包名、微信配置、支付配置、所有相关配置）
     * @return 结果
     */
    public int insertAppInfo(AppInfo appInfo);

    /**
     * 修改app应用相关信息（包名、微信配置、支付配置、所有相关配置）
     *
     * @param appInfo app应用相关信息（包名、微信配置、支付配置、所有相关配置）
     * @return 结果
     */
    public int updateAppInfo(AppInfo appInfo);

    /**
     * 删除app应用相关信息（包名、微信配置、支付配置、所有相关配置）
     *
     * @param id app应用相关信息（包名、微信配置、支付配置、所有相关配置）ID
     * @return 结果
     */
    public int deleteAppInfoById(Long id);

    /**
     * 批量删除app应用相关信息（包名、微信配置、支付配置、所有相关配置）
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteAppInfoByIds(Long[] ids);

}
