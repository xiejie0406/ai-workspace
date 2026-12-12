package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.Excel;
import com.ruoyi.mixun.common.compatmodel.SuperEntityWithOperator;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

/**
 * 手机黑名单对象 m_user_mobile_blacklist
 *
 * @author ruoyi
 * @date 2021-08-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@Accessors(chain = true)
@TableName(value = "m_user_mobile_blacklist", autoResultMap = true)
public class UserMobileBlacklist extends SuperEntityWithOperator
{
    private static final long serialVersionUID = 1L;


    /** 手机号 */
    @Excel(name = "手机号")
    private String mobile;

    /** 关联的uid */
    @Excel(name = "关联的uid")
    private Long uid;

}
