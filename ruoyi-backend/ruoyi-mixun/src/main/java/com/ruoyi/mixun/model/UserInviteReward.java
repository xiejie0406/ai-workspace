package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.Excel;
import com.ruoyi.mixun.common.compatmodel.SuperEntityWithOperator;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.math.BigDecimal;

/**
 * 用户邀请对象 m_user_invite_reward
 *
 * @author ruoyi
 * @date 2021-08-05
 */
@Getter
@Setter
@ToString(callSuper = true)
@Accessors(chain = true)
@TableName(value = "m_user_invite_reward", autoResultMap = true)
public class UserInviteReward extends SuperEntityWithOperator {

    private static final long serialVersionUID=1L;

    /** 用户uid */
    @Excel(name = "用户uid" )
    private Long uid;
    /** 受邀用户uid */
    @Excel(name = "受邀用户uid" )
    private Long inviteeUid;
    /** 奖励日期 */
    @Excel(name = "奖励日期" )
    private String rewardDate;
    /** 钻石数量 */
    @Excel(name = "钻石数量" )
    private BigDecimal diamondAmount;
    @Excel(name = "积分数量" )
    private Integer crystalAmount;


}
