package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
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
 * 用户对象 userinfo
 *
 * @author ruoyi
 * @date 2022-11-28
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@ApiModel(value="Userinfo对象", description="平台用户资料 ")
@TableName("w_user_info")
public class Userinfo
{
    private static final long serialVersionUID = 1L;

    /** id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** uid*/
    @Excel(name = "uid")
    private Long uid;

    /** 昵称 */
    @Excel(name = "自己平台用户昵称")
    @ApiModelProperty(value = "自己平台用户昵称")
    private String nickname;

    /** 头像 */
    @Excel(name = "自己平台用户头像")
    @ApiModelProperty(value = "自己平台用户头像")
    private String icon;

    /** 城市 */
    @Excel(name = "城市")
    @ApiModelProperty(value = "城市")
    private String city;

    /** 性别 */
    @Excel(name = "性别")
    @ApiModelProperty(value = "性别 0：未知、1：男、2：女")
    private String sex;

    /** 年龄 */
    @Excel(name = "年龄")
    @ApiModelProperty(value = "年龄")
    private String age;

    /** 星座 */
    @Excel(name = "星座")
    @ApiModelProperty(value = "星座")
    private String constellation;

    /** 身高 */
    @Excel(name = "身高")
    @ApiModelProperty(value = "身高")
    private String height;

    /** 生肖 */
    @Excel(name = "生肖")
    @ApiModelProperty(value = "生肖")
    private String zodiac;

    /** 颜值自评 */
    @Excel(name = "颜值自评")
    @ApiModelProperty(value = "颜值自评")
    private String faceScore;

    /** 用户状态（默认1是开放，0是关闭） */
    @Excel(name = "用户状态", readConverterExp = "1是开放，0是关闭")
    @ApiModelProperty(value = "1是开放，0是关闭")
    private Integer userStatus;

    /** 联系方式 */
    @Excel(name = "联系方式")
    @ApiModelProperty(value = "联系方式")
    private String phone;

    @ApiModelProperty(value = "密询号")
    private String mixunId;

    /** 会员等级 */
    @Excel(name = "会员等级")
    @ApiModelProperty(value = "会员等级")
    private Integer memberLevel;

    private Integer status;

    /** 邀请二维码 */
    @Excel(name = "邀请二维码")
    @ApiModelProperty(value = "邀请二维码")
    private String qrcode;

    @Excel(name = "联系二维码")
    @ApiModelProperty(value = "联系二维码")
    private String contactQrcode;

    @Excel(name = "ip")
    @ApiModelProperty(value = "ip")
    private String ip;

    @Excel(name = "ip城市")
    @ApiModelProperty(value = "ip城市")
    private String ipCity;

    @ApiModelProperty(value = "会员次数")
    private Integer memberTimes;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    @TableField(exist = false)
    @ApiModelProperty(value = "备注原因")
    private String remark;

    @ApiModelProperty(value = "关于我")
    private String aboutMe;

    @ApiModelProperty(value = "备注名")
    private String remarkName;

    @ApiModelProperty(value = "初始化状态 0注册 1实名认证")
    private Integer initialized;

    @ApiModelProperty(value = "个性签名")
    private String personalSign;
}
