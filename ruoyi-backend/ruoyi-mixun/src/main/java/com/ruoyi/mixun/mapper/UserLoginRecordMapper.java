package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserLoginRecord;

import java.util.List;

/**
 * 用户设备Mapper接口
 *
 * @author ruoyi
 * @date 2021-08-06
 */
public interface UserLoginRecordMapper extends BaseMapper<UserLoginRecord> {
    /**
     * 查询用户设备
     *
     * @param id 用户设备ID
     * @return 用户设备
     */
    public UserLoginRecord selectUserLoginRecordById(Long id);

    /**
     * 查询用户设备列表
     *
     * @param userDeviceInfo 用户设备
     * @return 用户设备集合
     */
    public List<UserLoginRecord> selectUserLoginRecordList(UserLoginRecord userDeviceInfo);

                                                                                
    /**
     * 新增用户设备
     *
     * @param userDeviceInfo 用户设备
     * @return 结果
     */
    public int insertUserLoginRecord(UserLoginRecord userDeviceInfo);

    /**
     * 修改用户设备
     *
     * @param userDeviceInfo 用户设备
     * @return 结果
     */
    public int updateUserLoginRecord(UserLoginRecord userDeviceInfo);

    /**
     * 删除用户设备
     *
     * @param id 用户设备ID
     * @return 结果
     */
    public int deleteUserLoginRecordById(Long id);

    /**
     * 批量删除用户设备
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteUserLoginRecordByIds(Long[] ids);
    
}
