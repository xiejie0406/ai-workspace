package com.ruoyi.mixun.admin.service.business.impl;

import com.ruoyi.mixun.admin.service.business.IUserEnrollService;
import com.ruoyi.mixun.model.UserEnroll;
import com.ruoyi.mixun.mapper.UserEnrollMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 任务完成记录Service业务层处理
 *
 * @author ruoyi
 * @date 2023-03-22
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.UserEnrollServiceImpl")
public class UserEnrollServiceImpl implements IUserEnrollService {
    @Autowired
    private UserEnrollMapper userEnrollMapper;

    /**
     * 查询任务完成记录
     *
     * @param id 任务完成记录主键
     * @return 任务完成记录
     */
    @Override
    public UserEnroll selectUserEnrollById(Long id) {
        return userEnrollMapper.selectUserEnrollById(id);
    }

    /**
     * 查询任务完成记录列表
     *
     * @param userEnroll 任务完成记录
     * @return 任务完成记录
     */
    @Override
    public List<UserEnroll> selectUserEnrollList(UserEnroll userEnroll) {
        return userEnrollMapper.selectUserEnrollList(userEnroll);
    }

    /**
     * 新增任务完成记录
     *
     * @param userEnroll 任务完成记录
     * @return 结果
     */
    @Override
    public int insertUserEnroll(UserEnroll userEnroll) {
        return userEnrollMapper.insertUserEnroll(userEnroll);
    }

    /**
     * 修改任务完成记录
     *
     * @param userEnroll 任务完成记录
     * @return 结果
     */
    @Override
    public int updateUserEnroll(UserEnroll userEnroll) {
        return userEnrollMapper.updateUserEnroll(userEnroll);
    }

    /**
     * 批量删除任务完成记录
     *
     * @param ids 需要删除的任务完成记录主键
     * @return 结果
     */
    @Override
    public int deleteUserEnrollByIds(Long[] ids) {
        return userEnrollMapper.deleteUserEnrollByIds(ids);
    }

    /**
     * 删除任务完成记录信息
     *
     * @param id 任务完成记录主键
     * @return 结果
     */
    @Override
    public int deleteUserEnrollById(Long id) {
        return userEnrollMapper.deleteUserEnrollById(id);
    }
}
