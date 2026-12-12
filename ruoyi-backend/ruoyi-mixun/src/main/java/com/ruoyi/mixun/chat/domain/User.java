package com.ruoyi.mixun.chat.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 登录信息对象 login
 *
 * @author ruoyi
 * @date 2023-02-28
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@TableName(value = "w_user", autoResultMap = true)
public class User
{
    private static final long serialVersionUID = 1L;

    /** 编号 */
    @TableId(value = "uid", type = IdType.AUTO)
    private Long uid;

    /** 昵称 */
    private String nickname;

    /** 头像 */
    private String icon;

    /** 公众号openid */
    private String openid;

    private String openidMp;

    /** 手机号 */
    private String phone;

    private String mixunId;


    private String registerId;

    private String password;

    private String unionid;

    private Long shareUid;

    private String sessionKey;

    private String ch;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date cancelTime;

}
