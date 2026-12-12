package com.ruoyi.mixun.chat.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 用户对象 userinfo
 *
 * @author ruoyi
 * @date 2022-11-28
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@TableName("w_user_info")
public class Userinfo {
    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * uid
     */
    private Long uid;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像
     */
    private String icon;

    /**
     * 城市
     */
    private String city;

    /**
     * 性别
     */
    private String sex;

    /**
     * 年龄
     */
    private String age;

    /**
     * 星座
     */
    private String constellation;

    /**
     * 身高
     */
    private String height;

    /**
     * 生肖
     */
    private String zodiac;

    /**
     * 颜值自评
     */
    private String faceScore;

    /**
     * 用户状态（默认1是开放，0是关闭）
     */
    private Integer userStatus;

    /**
     * 联系方式
     */
    private String phone;

    /**
     * 会员等级
     */
    private Integer memberLevel;

    /**
     * 邀请二维码
     */
    private String qrcode;

    private String contactQrcode;

    private String ip;

    private String ipCity;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    @TableField(exist = false)
    private String remark;

    private String aboutMe;

}
