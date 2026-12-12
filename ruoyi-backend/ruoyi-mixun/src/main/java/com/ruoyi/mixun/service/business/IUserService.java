package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.dto.UserLoginResultDTO;
import com.ruoyi.mixun.dto.business.UserLoginReply;
import com.ruoyi.mixun.util.jiguang.JiGuangVerifyResult;
import com.ruoyi.mixun.util.tiktok.dto.TikTokSessionKeyDTO;
import com.ruoyi.mixun.util.weixin.WxLoginResultDTO;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 登录信息Service接口
 *
 * @author ruoyi
 * @date 2022-11-18
 */
public interface IUserService extends IService<User>
{

    User getUserByIdWithCache(Long id);

    public UserLoginResultDTO loginByWx(WxLoginResultDTO wxLoginResultDTO, CommonParam commonParam, Long inviterUid);

    public UserLoginResultDTO loginByJiGuang(JiGuangVerifyResult verifyResult, CommonParam commonParam, Long inviterUid);

    public UserLoginReply loginByTikTok(TikTokSessionKeyDTO tikTokSessionKeyDTO, CommonParam commonParam) throws InterruptedException;

    public Long getUidByToken(String token);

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
     * 批量删除登录信息
     *
     * @param userids 需要删除的登录信息主键集合
     * @return 结果
     */
    public int deleteUserByUserids(Long[] userids);

    /**
     * 删除登录信息信息
     *
     * @param userid 登录信息主键
     * @return 结果
     */
    public int deleteUserByUserid(Long userid);

    int insertinfo(Map<String, Object> info);

    public int insert(User user);

    public void initUserOtherInfo(Long uid);

    List selectOpenid(Map<String, Object> info);

    public User selectByOpenid(String openid);

    public User selectNormalUserByMobile(String mobile);

    public User selectByMobile(String mobile);

    public User selectByMobileOrOpenid(String mobile, String openid, String unionid) throws Exception;

    List selectname(String otheropenid);

    String selectPhone(String preopenid);

    List selectuserid(Map<String, Object> info);

    List selectis(String openid);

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

    void logout(String token);


    User selectNormalUserByPassword(String mixunId);

    User selectByMixunId(String mixunId);
}
