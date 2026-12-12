package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserCancelRecord;

import java.util.List;

/**
 * 用户注销记录Mapper接口
 *
 * @author ruoyi
 * @date 2021-08-05
 */
public interface UserCancelRecordMapper extends BaseMapper<UserCancelRecord> {
    /**
     * 查询用户注销记录
     *
     * @param id 用户注销记录ID
     * @return 用户注销记录
     */
    public UserCancelRecord selectCancelAccountRecordById(Long id);

    /**
     * 查询用户注销记录列表
     *
     * @param cancelAccountRecord 用户注销记录
     * @return 用户注销记录集合
     */
    public List<UserCancelRecord> selectCancelAccountRecordList(UserCancelRecord cancelAccountRecord);

                                                                                            
    /**
     * 新增用户注销记录
     *
     * @param cancelAccountRecord 用户注销记录
     * @return 结果
     */
    public int insertCancelAccountRecord(UserCancelRecord cancelAccountRecord);

    /**
     * 修改用户注销记录
     *
     * @param cancelAccountRecord 用户注销记录
     * @return 结果
     */
    public int updateCancelAccountRecord(UserCancelRecord cancelAccountRecord);

    /**
     * 删除用户注销记录
     *
     * @param id 用户注销记录ID
     * @return 结果
     */
    public int deleteCancelAccountRecordById(Long id);

    /**
     * 批量删除用户注销记录
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteCancelAccountRecordByIds(Long[] ids);
    
}
