package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.UserLookRecord;
import com.ruoyi.mixun.model.Userinfo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 查看用户Service接口
 *
 * @author ruoyi
 * @date 2022-11-23
 */
public interface IUserLookRecordService extends IService<UserLookRecord>
{

    public void unlockUser(Long uidBy, Long targetUid, Integer consumePints) throws Exception;

    /**
     * 查询查看用户
     *
     * @param bId 查看用户主键
     * @return 查看用户
     */
    public UserLookRecord selectUserLookRecordByBId(Long bId);

    /**
     * 查询查看用户列表
     *
     * @param userLookRecord 查看用户
     * @return 查看用户集合
     */
    public List<UserLookRecord> selectUserLookRecordList(UserLookRecord userLookRecord);

    /**
     * 新增查看用户
     *
     * @param userLookRecord 查看用户
     * @return 结果
     */
    public int insertUserLookRecord(UserLookRecord userLookRecord);

    /**
     * 修改查看用户
     *
     * @param userLookRecord 查看用户
     * @return 结果
     */
    public int updateUserLookRecord(UserLookRecord userLookRecord);

    /**
     * 批量删除查看用户
     *
     * @param bIds 需要删除的查看用户主键集合
     * @return 结果
     */
    public int deleteUserLookRecordByBIds(Long[] bIds);

    /**
     * 删除查看用户信息
     *
     * @param bId 查看用户主键
     * @return 结果
     */
    public int deleteUserLookRecordByBId(Long bId);

    int BuyNumber(Map<String, Object> info);

    List selectOpenid(Map<String, Object> info);

    int insertbind(HashMap<String, Object> bind);

    List selectbind(HashMap<String, Object> bind);

    List<Map> selectUserbybuy(String openid);

    List<Map> selectbuy();

    int updatebuystatus(HashMap<String, Object> bind);
}
