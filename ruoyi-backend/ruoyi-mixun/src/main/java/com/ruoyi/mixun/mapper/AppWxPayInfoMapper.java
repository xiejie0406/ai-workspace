package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.AppWxPayInfo;

import java.util.List;

/**
 * app应用相关信息Mapper接口
 *
 * @author ruoyi
 * @date 2021-08-05
 */
public interface AppWxPayInfoMapper extends BaseMapper<AppWxPayInfo> {
    /**
     * 查询app应用相关信息
     *
     * @param id app应用相关信息ID
     * @return app应用相关信息
     */
    public AppWxPayInfo selectWxPayInfoById(Long id);

    /**
     * 查询app应用相关信息列表
     *
     * @param wxPayInfo app应用相关信息
     * @return app应用相关信息集合
     */
    public List<AppWxPayInfo> selectWxPayInfoList(AppWxPayInfo wxPayInfo);


    /**
     * 新增app应用相关信息
     *
     * @param wxPayInfo app应用相关信息
     * @return 结果
     */
    public int insertWxPayInfo(AppWxPayInfo wxPayInfo);

    /**
     * 修改app应用相关信息
     *
     * @param wxPayInfo app应用相关信息
     * @return 结果
     */
    public int updateWxPayInfo(AppWxPayInfo wxPayInfo);

    /**
     * 删除app应用相关信息
     *
     * @param id app应用相关信息ID
     * @return 结果
     */
    public int deleteWxPayInfoById(Long id);

    /**
     * 批量删除app应用相关信息
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteWxPayInfoByIds(Long[] ids);

}
