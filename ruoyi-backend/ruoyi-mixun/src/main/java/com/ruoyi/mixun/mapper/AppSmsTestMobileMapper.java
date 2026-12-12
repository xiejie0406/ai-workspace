package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.AppSmsTestMobile;

import java.util.List;

/**
 * 测试手机号Mapper接口
 *
 * @author ruoyi
 * @date 2021-08-06
 */
public interface AppSmsTestMobileMapper extends BaseMapper<AppSmsTestMobile> {
    /**
     * 查询测试手机号
     *
     * @param id 测试手机号ID
     * @return 测试手机号
     */
    public AppSmsTestMobile selectSmsTestMobileById(Long id);

    /**
     * 查询测试手机号列表
     *
     * @param smsTestMobile 测试手机号
     * @return 测试手机号集合
     */
    public List<AppSmsTestMobile> selectSmsTestMobileList(AppSmsTestMobile smsTestMobile);


    /**
     * 新增测试手机号
     *
     * @param smsTestMobile 测试手机号
     * @return 结果
     */
    public int insertSmsTestMobile(AppSmsTestMobile smsTestMobile);

    /**
     * 修改测试手机号
     *
     * @param smsTestMobile 测试手机号
     * @return 结果
     */
    public int updateSmsTestMobile(AppSmsTestMobile smsTestMobile);

    /**
     * 删除测试手机号
     *
     * @param id 测试手机号ID
     * @return 结果
     */
    public int deleteSmsTestMobileById(Long id);

    /**
     * 批量删除测试手机号
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteSmsTestMobileByIds(Long[] ids);

}
