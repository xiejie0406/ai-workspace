package com.ruoyi.mixun.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class ModifyUserInfoParam implements Serializable {
    private static final long serialVersionUID = -6856573393414523583L;

    private String nickname;
    @ApiModelProperty("性别 0：未知、1：男、2：女")
    private String sex;
    private String age;
    private String prov;
    @ApiModelProperty("城市")
    private String city;
    @ApiModelProperty("头像")
    private String avatarUrl;
    @ApiModelProperty("个性签名")
    private String signature;
    @ApiModelProperty("婚姻：未婚、已婚")
    private String marry;
    @ApiModelProperty("星座")
    private String constellation;
    @ApiModelProperty("身高")
    private String height;
    @ApiModelProperty("生肖")
    private String zodiac;
    @ApiModelProperty("颜值自评")
    private String faceScore;
    @ApiModelProperty("收入")
    private String income;
    @ApiModelProperty("学历")
    private String edu;
    @ApiModelProperty("家乡")
    private String homeland;
    @ApiModelProperty("职业")
    private String job;
    @ApiModelProperty("手机号")
    private String phone;

    @ApiModelProperty("用户状态 1是开放，0是关闭")
    private Integer userStatus;

    @ApiModelProperty("短信验证码")
//    @NotBlank(message = "短信验证码不能为空")
    private String smsCode;
    @NotNull(message = "是否是发布不能为空")
    @ApiModelProperty("是否是发布")
    private Boolean isPublish;

    @ApiModelProperty(value = "关于我")
    private String aboutMe;

    @ApiModelProperty(value = "联系二维码")
    private String contactQrcode;
    @ApiModelProperty(value = "备注名")
    private String remarkName;
    @ApiModelProperty(value = "个性签名")
    private String personalSign;
}
