package com.ruoyi.mixun.mapper;

import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserSpouseConfig;
import com.ruoyi.mixun.model.Userinfo;

/**
 * 条件Mapper接口
 *
 * @author ruoyi
 * @date 2022-11-07
 */
public interface UserSpouseConfigMapper extends BaseMapper<UserSpouseConfig>
{
    /**
     * 查询条件
     *
     * @param id 条件主键
     * @return 条件
     */
    public UserSpouseConfig selectUserSpouseConfigById(Long id);

    /**
     * 查询条件列表
     *
     * @param userSpouseConfig 条件
     * @return 条件集合
     */
    public List<UserSpouseConfig> selectUserSpouseConfigList(UserSpouseConfig userSpouseConfig);

    /**
     * 新增条件
     *
     * @param userSpouseConfig 条件
     * @return 结果
     */
    public int insertUserSpouseConfig(UserSpouseConfig userSpouseConfig);

    /**
     * 修改条件
     *
     * @param userSpouseConfig 条件
     * @return 结果
     */
    public int updateUserSpouseConfig(UserSpouseConfig userSpouseConfig);

    /**
     * 删除条件
     *
     * @param id 条件主键
     * @return 结果
     */
    public int deleteUserSpouseConfigById(Long id);

    /**
     * 批量删除条件
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteUserSpouseConfigByIds(Long[] ids);

    int insertConditioninfo(Map<String, Object> info);

    List<UserSpouseConfig> selectCondition();

    List selectConditioninfo(Map<String, Object> info);

    int updateUserSpouseConfiginfo(Map<String, Object> info);
}
