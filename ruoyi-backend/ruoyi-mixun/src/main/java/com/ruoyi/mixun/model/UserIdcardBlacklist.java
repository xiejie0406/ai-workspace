package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.Excel;
import com.ruoyi.mixun.common.compatmodel.SuperEntityWithOperator;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

/**
 * 封禁身份证对象 m_user_idcard_blacklist
 *
 * @author ruoyi
 * @date 2021-08-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@Accessors(chain = true)
@TableName(value = "m_user_idcard_blacklist", autoResultMap = true)
public class UserIdcardBlacklist extends SuperEntityWithOperator {

    private static final long serialVersionUID=1L;

    /** 身份证号 */
    @Excel(name = "身份证号" )
    private String idCard;
    /** 用户ID */
    @Excel(name = "用户ID" )
    private Long uid;


}
