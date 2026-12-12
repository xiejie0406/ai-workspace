package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.Excel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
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
@ApiModel(value="User对象", description="平台用户信息数据")
@TableName(value = "w_user", autoResultMap = true)
public class User
{
    private static final long serialVersionUID = 1L;

    /** 编号 */
    @TableId(value = "uid", type = IdType.AUTO)
    private Long uid;

    /** 昵称 */
    @Excel(name = "微信昵称")
    @ApiModelProperty(value = "微信昵称")
    private String nickname;

    /** 头像 */
    @ApiModelProperty(value = "微信头像")
    @Excel(name = "微信头像")
    private String icon;

    /** 公众号openid */
    @Excel(name = "公众号openid")
    private String openid;

    @Excel(name = "小程序openid")
    private String openidMp;

    /** 手机号 */
    @Excel(name = "手机号")
    private String phone;

    @ApiModelProperty(value = "密询号")
    private String mixunId;


    @ApiModelProperty(value = "注册id")
    private String registerId;

    @ApiModelProperty(value = "密码")
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
    @com.alibaba.fastjson.annotation.JSONField(serialize = false, deserialize = true)
    @com.alibaba.fastjson2.annotation.JSONField(serialize = false, deserialize = true)
    @lombok.ToString.Exclude
    private String password;

    /** 标识 */
    @Excel(name = "标识")
    private String unionid;

    @Excel(name = "分享人uid")
    private Long shareUid;

    private Integer rewardCount;

    private Integer focusRewards;



    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
    @com.alibaba.fastjson.annotation.JSONField(serialize = false, deserialize = true)
    @com.alibaba.fastjson2.annotation.JSONField(serialize = false, deserialize = true)
    @lombok.ToString.Exclude
    private String sessionKey;

    private String ch;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date mixunTime;

    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date cancelTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date unlockTime;

    private Integer gagStatus;

    private Integer talkStatus;





}
