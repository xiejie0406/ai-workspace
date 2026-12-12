package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.Userinfo;
import com.ruoyi.mixun.dto.AdminUserInfoDto;
import org.apache.ibatis.annotations.Select;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 个人信息Mapper接口
 *
 * @author ruoyi
 * @date 2022-11-07
 */
public interface UserinfoMapper extends BaseMapper<Userinfo>
{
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

    /**
     * 删除个人信息
     *
     * @param userid 个人信息主键
     * @return 结果
     */
    public int deleteUserinfoByUserid(Long userid);

    /**
     * 批量删除个人信息
     *
     * @param userids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteUserinfoByUserids(Long[] userids);

    int insertinfo(Map<String, Object> info);

    List selectAppId(Map<String, Object> info);

    List selectUserinfo(Map<String, Object> info);

    int updateinfo(Map<String, Object> info);

    String selectV(Map<String, Object> info);

    List selectSelf(Map<String, Object> info);

    List selectBuy(List<Map> openid);

    int updateSelf(Map<String, Object> info);

    int aginSelf(Map<String, Object> info);

    List selectrandom(Map<String, Object> info);

    int updateV(HashMap<String, Object> openid);

    List selectSelf1(Map<String, Object> info);

    Userinfo selectQrcode(Map<String, Object> map);

    int updateMember(Map<String, Object> map);

    int selectStatus(HashMap<String, Object> openiddmap);

    List<Map> selectBuy1(String openid1);

    String selectopenid(String phone);


    List<AdminUserInfoDto> selectNameIcon(List<Long> uids);

    @Select("select uid, nickname, icon from w_user_info where uid=#{uidBy}")
    AdminUserInfoDto selectNameIconById(Long uidBy);

    @Select("select nickname from w_user_info where uid=#{uid}")
    String selectNicknameByUId(Long uid);
}
