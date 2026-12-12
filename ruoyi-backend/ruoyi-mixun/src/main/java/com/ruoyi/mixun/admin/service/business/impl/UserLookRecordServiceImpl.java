package com.ruoyi.mixun.admin.service.business.impl;

import com.ruoyi.mixun.model.UserLookRecord;
import com.ruoyi.mixun.mapper.UserLookRecordMapper;
import com.ruoyi.mixun.admin.service.business.IUserLookRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 查看用户Service业务层处理
 *
 * @author ruoyi
 * @date 2022-11-23
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.UserLookRecordServiceImpl")
public class UserLookRecordServiceImpl implements IUserLookRecordService {
    @Autowired
    private UserLookRecordMapper userLookRecordMapper;

    /**
     * 查询查看用户
     *
     * @param bId 查看用户主键
     * @return 查看用户
     */
    @Override
    public UserLookRecord selectUserLookRecordByBId(Long bId) {
        return userLookRecordMapper.selectUserLookRecordById(bId);
    }

    /**
     * 查询查看用户列表
     *
     * @param userLookRecord 查看用户
     * @return 查看用户
     */
    @Override
    public List<UserLookRecord> selectUserLookRecordList(UserLookRecord userLookRecord) {
        return userLookRecordMapper.selectUserLookRecordList(userLookRecord);
    }

    /**
     * 新增查看用户
     *
     * @param userLookRecord 查看用户
     * @return 结果
     */
    @Override
    public int insertUserLookRecord(UserLookRecord userLookRecord) {
        return userLookRecordMapper.insertUserLookRecord(userLookRecord);
    }

    /**
     * 修改查看用户
     *
     * @param userLookRecord 查看用户
     * @return 结果
     */
    @Override
    public int updateUserLookRecord(UserLookRecord userLookRecord) {
        return userLookRecordMapper.updateUserLookRecord(userLookRecord);
    }

    /**
     * 批量删除查看用户
     *
     * @param bIds 需要删除的查看用户主键
     * @return 结果
     */
    @Override
    public int deleteUserLookRecordByBIds(Long[] bIds) {
        return userLookRecordMapper.deleteUserLookRecordByIds(bIds);
    }

    /**
     * 删除查看用户信息
     *
     * @param bId 查看用户主键
     * @return 结果
     */
    @Override
    public int deleteUserLookRecordByBId(Long bId) {
        return userLookRecordMapper.deleteUserLookRecordById(bId);
    }


    /*查询被查看的数量*/
    @Override
    public int BuyNumber(Map<String, Object> info) {
        return userLookRecordMapper.BuyNumber(info);
    }


    /*查询我们的openid*/
    @Override
    public List selectOpenid(Map<String, Object> info) {
        return userLookRecordMapper.selectOpenid(info);
    }


    /*添加我们的这种绑定的关系*/
    @Override
    public int insertbind(HashMap<String, Object> bind) {
        return userLookRecordMapper.insertbind(bind);
    }


    /*查询已经被绑定过了*/
    @Override
    public List selectbind(HashMap<String, Object> bind) {
        return userLookRecordMapper.selectbind(bind);
    }


    /*查询购买人*/
    @Override
    public List<Map> selectUserbybuy(String openid) {
        return userLookRecordMapper.selectUserbybuy(openid);
    }

    //查询一个月的日期
    @Override
    public List<Map> selectbuy() {
        return userLookRecordMapper.selectbuy();
    }

    //修改状态
    @Override
    public int updatebuystatus(HashMap<String, Object> bind) {
        return userLookRecordMapper.updatebuystatus(bind);
    }
}
