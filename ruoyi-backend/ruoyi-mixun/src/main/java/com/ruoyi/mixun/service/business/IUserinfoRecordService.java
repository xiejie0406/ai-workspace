package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.UserinfoRecord;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 个人信息Service接口
 *
 * @author ruoyi
 * @date 2022-11-07
 */
public interface IUserinfoRecordService extends IService<UserinfoRecord> {
    /**
     * 查询个人信息
     *
     * @param userid 个人信息主键
     * @return 个人信息
     */
    public UserinfoRecord selectUserinfoById(Long userid);


    /**
     * 查询个人信息列表
     *
     * @param userinfo 个人信息
     * @return 个人信息集合
     */
    public List<UserinfoRecord> selectUserinfoList(UserinfoRecord userinfo);

    public UserinfoRecord searchUser(UserinfoRecord userinfo, List<Long> excludeUidList);

    /**
     * 新增个人信息
     *
     * @param userinfo 个人信息
     * @return 结果
     */
    public int insertUserinfo(UserinfoRecord userinfo);

    /**
     * 修改个人信息
     *
     * @param userinfo 个人信息
     * @return 结果
     */
    public int updateUserinfo(UserinfoRecord userinfo);

    public boolean updateUserinfoByUid(UserinfoRecord userinfo);
    /**
     * 批量删除个人信息
     *
     * @param userids 需要删除的个人信息主键集合
     * @return 结果
     */
    public int deleteUserinfoByUserids(Long[] userids);

    /**
     * 删除个人信息信息
     *
     * @param userid 个人信息主键
     * @return 结果
     */
    public int deleteUserinfoByUserid(Long userid);

    int insertinfo(Map<String, Object> info);

    List selectAppId(Map<String, Object> info);

    List selectUserinfo(Map<String, Object> info);

    int updateinfo(Map<String, Object> info);

    public boolean saveOrUpdateUserinfo(UserinfoRecord userinfo);

    String selectV(Map<String, Object> info);

    List selectSelf(Map<String, Object> info);

    List selectBuy(List<Map> openid);

    int updateSelf(Map<String, Object> info);

    int aginSelf(Map<String, Object> info);

    List selectrandom(Map<String, Object> info);

    int updateV(HashMap<String, Object> openid);

    public boolean updateMemberLevel(Long uid, Integer level);


    List selectSelf1(Map<String, Object> info);

    UserinfoRecord selectQrcode(Map<String, Object> map);

    int updateMember(Map<String, Object> map);

    int selectStatus(HashMap<String, Object> openiddmap);

    public UserinfoRecord selectByUid(Long uid);

    List<Map> selectBuy1(String openid1);

    String selectopenid(String phone);
}
