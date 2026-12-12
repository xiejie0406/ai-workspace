package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.Userinfo;
import com.ruoyi.mixun.dto.AdminUserInfoDto;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 个人信息Service接口
 *
 * @author ruoyi
 * @date 2022-11-07
 */
public interface IUserinfoService extends IService<Userinfo> {
    /**
     * 查询个人信息
     *
     * @param userid 个人信息主键
     * @return 个人信息
     */
    public Userinfo selectUserinfoById(Long userid);


    /**
     * 查询个人信息列表
     *
     * @param userinfo 个人信息
     * @return 个人信息集合
     */
    public List<Userinfo> selectUserinfoList(Userinfo userinfo);

    public Userinfo searchRandomOneUser(Userinfo userinfo, List<Long> excludeUidList);

    public List<Userinfo> searchUserList(Userinfo userinfo, List<Long> excludeUidList);

    /**
     * 新增个人信息
     *
     * @param userinfo 个人信息
     * @return 结果
     */
    public int insertUserinfo(Userinfo userinfo);

    /**
     * 修改个人信息
     *
     * @param userinfo 个人信息
     * @return 结果
     */
    public int updateUserinfo(Userinfo userinfo);

    public boolean updateUserinfoByUid(Userinfo userinfo);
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

    public boolean saveOrUpdateUserinfo(Userinfo userinfo);

    String selectV(Map<String, Object> info);

    List selectSelf(Map<String, Object> info);

    List selectBuy(List<Map> openid);

    int updateSelf(Map<String, Object> info);

    int aginSelf(Map<String, Object> info);

    List selectrandom(Map<String, Object> info);

    int updateV(HashMap<String, Object> openid);

    public boolean updateMemberLevel(Long uid, Integer level);

    List selectSelf1(Map<String, Object> info);

    Userinfo selectQrcode(Map<String, Object> map);

    int updateMember(Map<String, Object> map);

    int selectStatus(HashMap<String, Object> openiddmap);

    public Userinfo selectByUid(Long uid);

    public List<Userinfo> selectListByUidList(List<Long> uidList);

    List<Map> selectBuy1(String openid1);

    String selectopenid(String phone);

    public Integer getPrivilegeLevel(Integer memberLevel);

    List<AdminUserInfoDto> selectNameIcon(List<Long> split);

    AdminUserInfoDto selectNameIconById(Long uidBy);

    String selectNicknameByUId(Long uid);
}
