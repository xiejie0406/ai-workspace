package com.ruoyi.mixun.admin.service.business.impl;

import com.ruoyi.mixun.model.UserSpouseConfig;
import com.ruoyi.mixun.mapper.UserSpouseConfigMapper;
import com.ruoyi.mixun.admin.service.business.IUserSpouseConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 条件Service业务层处理
 *
 * @author ruoyi
 * @date 2022-11-07
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.UserSpouseConfigServiceImpl")
public class UserSpouseConfigServiceImpl implements IUserSpouseConfigService {
    @Autowired
    private UserSpouseConfigMapper userSpouseConfigMapper;

    /**
     * 查询条件
     *
     * @param id 条件主键
     * @return 条件
     */
    @Override
    public UserSpouseConfig selectUserSpouseConfigById(Long id) {
        return userSpouseConfigMapper.selectUserSpouseConfigById(id);
    }

    /**
     * 查询条件列表
     *
     * @param userSpouseConfig 条件
     * @return 条件
     */
    @Override
    public List<UserSpouseConfig> selectUserSpouseConfigList(UserSpouseConfig userSpouseConfig) {
        return userSpouseConfigMapper.selectUserSpouseConfigList(userSpouseConfig);
    }

    /**
     * 新增条件
     *
     * @param userSpouseConfig 条件
     * @return 结果
     */
    @Override
    public int insertUserSpouseConfig(UserSpouseConfig userSpouseConfig) {
        return userSpouseConfigMapper.insertUserSpouseConfig(userSpouseConfig);
    }

    /**
     * 修改条件
     *
     * @param userSpouseConfig 条件
     * @return 结果
     */
    @Override
    public int updateUserSpouseConfig(UserSpouseConfig userSpouseConfig) {
        return userSpouseConfigMapper.updateUserSpouseConfig(userSpouseConfig);
    }

    /**
     * 批量删除条件
     *
     * @param ids 需要删除的条件主键
     * @return 结果
     */
    @Override
    public int deleteUserSpouseConfigByIds(Long[] ids) {
        return userSpouseConfigMapper.deleteUserSpouseConfigByIds(ids);
    }

    /**
     * 删除条件信息
     *
     * @param id 条件主键
     * @return 结果
     */
    @Override
    public int deleteUserSpouseConfigById(Long id) {
        return userSpouseConfigMapper.deleteUserSpouseConfigById(id);
    }


    /*添加数据*/
    @Override
    public int insertConditioninfo(Map<String, Object> info) {
        return userSpouseConfigMapper.insertConditioninfo(info);
    }

    /*查询*/
    @Override
    public List<UserSpouseConfig> selectCondition() {
        return userSpouseConfigMapper.selectCondition();
    }

    /*查询条件是否已经有*/
    @Override
    public List selectConditioninfo(Map<String, Object> info) {
        return userSpouseConfigMapper.selectConditioninfo(info);
    }


    /*修改我们当前的数据*/
    @Override
    public int updateUserSpouseConfiginfo(Map<String, Object> info) {
        return userSpouseConfigMapper.updateUserSpouseConfiginfo(info);
    }
}
