package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserInviteReward;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户邀请Mapper接口
 *
 * @author ruoyi
 * @date 2021-08-05
 */
public interface UserInviteRewardMapper extends BaseMapper<UserInviteReward> {


    @Select("SELECT IFNULL(SUM(crystal_amount), 0) FROM m_user_invite_reward WHERE uid=#{uid}")
    Integer summaryRewards(Long uid);


    /**
     * 查询用户邀请
     *
     * @param id 用户邀请ID
     * @return 用户邀请
     */
    public UserInviteReward selectInviteRewardById(Long id);

    /**
     * 查询用户邀请列表
     *
     * @param inviteReward 用户邀请
     * @return 用户邀请集合
     */
    public List<UserInviteReward> selectInviteRewardList(UserInviteReward inviteReward);

                                                                                            
    /**
     * 新增用户邀请
     *
     * @param inviteReward 用户邀请
     * @return 结果
     */
    public int insertInviteReward(UserInviteReward inviteReward);

    /**
     * 修改用户邀请
     *
     * @param inviteReward 用户邀请
     * @return 结果
     */
    public int updateInviteReward(UserInviteReward inviteReward);

    /**
     * 删除用户邀请
     *
     * @param id 用户邀请ID
     * @return 结果
     */
    public int deleteInviteRewardById(Long id);

    /**
     * 批量删除用户邀请
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteInviteRewardByIds(Long[] ids);
    
}
