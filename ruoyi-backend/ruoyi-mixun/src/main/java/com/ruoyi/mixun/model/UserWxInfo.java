package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.Excel;
import com.ruoyi.mixun.common.compatmodel.SuperEntityWithOperator;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

/**
 * 用户微信对象 m_user_wx_info
 *
 * @author ruoyi
 * @date 2021-08-06
 */
@Getter
@Setter
@ToString(callSuper = true)
@Accessors(chain = true)
@TableName(value = "m_user_wx_info", autoResultMap = true)
public class UserWxInfo extends SuperEntityWithOperator {

    private static final long serialVersionUID=1L;

    /** uid */
    @Excel(name = "uid" )
    private Long uid;
    /** Openid */
    @Excel(name = "Openid" )
    private String openId;
    /** Unionid */
    @Excel(name = "Unionid" )
    private String unionId;
    /** 微信昵称 */
    @Excel(name = "微信昵称" )
    private String nickname;
    /** 微信性别  M-男，F-女 */
    @Excel(name = "微信性别  M-男，F-女" )
    private String sex;
    /** 微信头像 */
    @Excel(name = "微信头像" )
    private String headImgUrl;


}
