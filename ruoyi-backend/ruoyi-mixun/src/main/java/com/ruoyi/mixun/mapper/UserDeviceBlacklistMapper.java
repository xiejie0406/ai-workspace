package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserDeviceBlacklist;

import java.util.List;

/**
 * 设备黑名单Mapper接口
 *
 * @author ruoyi
 * @date 2021-08-06
 */
public interface UserDeviceBlacklistMapper extends BaseMapper<UserDeviceBlacklist> {
    /**
     * 查询设备黑名单
     *
     * @param id 设备黑名单ID
     * @return 设备黑名单
     */
    public UserDeviceBlacklist selectUserDeviceBlacklistById(Long id);

    /**
     * 查询设备黑名单列表
     *
     * @param userDeviceBlacklist 设备黑名单
     * @return 设备黑名单集合
     */
    public List<UserDeviceBlacklist> selectUserDeviceBlacklistList(UserDeviceBlacklist userDeviceBlacklist);


    /**
     * 新增设备黑名单
     *
     * @param userDeviceBlacklist 设备黑名单
     * @return 结果
     */
    public int insertUserDeviceBlacklist(UserDeviceBlacklist userDeviceBlacklist);

    /**
     * 修改设备黑名单
     *
     * @param userDeviceBlacklist 设备黑名单
     * @return 结果
     */
    public int updateUserDeviceBlacklist(UserDeviceBlacklist userDeviceBlacklist);

    /**
     * 删除设备黑名单
     *
     * @param id 设备黑名单ID
     * @return 结果
     */
    public int deleteUserDeviceBlacklistById(Long id);

    /**
     * 批量删除设备黑名单
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteUserDeviceBlacklistByIds(Long[] ids);

}
