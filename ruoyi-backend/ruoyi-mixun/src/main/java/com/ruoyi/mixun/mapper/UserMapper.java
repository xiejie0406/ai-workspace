package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.User;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 登录信息Mapper接口
 *
 * @author ruoyi
 * @date 2022-11-18
 */
public interface UserMapper extends BaseMapper<User>
{

    @Update("UPDATE w_user  SET member_level = #{newScore} WHERE id = #{uid} and member_level = #{oldScore}")
    int updateExposeScore(@Param("uid")Long uid, @Param("newScore")int newScore, @Param("oldScore")Integer oldScore);

    /**
     * 查询登录信息
     *
     * @param userid 登录信息主键
     * @return 登录信息
     */
    public User selectUserByUserid(Long userid);

    /**
     * 查询登录信息列表
     *
     * @param user 登录信息
     * @return 登录信息集合
     */
    public List<User> selectUserList(User user);

    /**
     * 新增登录信息
     *
     * @param user 登录信息
     * @return 结果
     */
    public int insertUser(User user);

    /**
     * 修改登录信息
     *
     * @param user 登录信息
     * @return 结果
     */
    public int updateUser(User user);

    /**
     * 删除登录信息
     *
     * @param userid 登录信息主键
     * @return 结果
     */
    public int deleteUserByUserid(Long userid);

    /**
     * 批量删除登录信息
     *
     * @param userids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteUserByUserids(Long[] userids);

    int insertinfo(Map<String, Object> info);

    List selectOpenid(Map<String, Object> info);

    List selectname(String otheropenid);

    String selectPhone(String preopenid);

    List selectuserid(Map<String, Object> info);

    List<Map> selectis(String openid);

    List selectuserinfo(Map<String, Object> info);

    List<Map> selectinfo(Map<String, Object> info);

    String selectmemberpoints(Map<String, Object> info);

    String selectsignpoints(Map<String, Object> info);

    String selectopenidh5(Map<String, Object> info);

    String selectphoneinfo(String unionId);

    String getred();

    int updateredok(Map<String, Object> info);

    int insertbindinfo(HashMap<String, Object> map);

    List<Map> selecthavebind(HashMap<String, Object> map);

    String selectOpenidby(String phone);

    List<Map> selectredok(String s);

    Map<String, Object> getredok();

    String selectId(String phone);

    List<User> getUserListByNickname(String nickname);

    @Update("UPDATE w_user SET status = 0,unlock_time = null WHERE uid = #{uid}")
    int updateUserUnLockStatus(Long uid);

    @Update("UPDATE w_user SET status = 2,unlock_time = #{unlockTime} WHERE uid = #{uid}")
    int updateUserUnLockTime(@Param("uid") Long uid, @Param("unlockTime") LocalDateTime unlockTime);
}
