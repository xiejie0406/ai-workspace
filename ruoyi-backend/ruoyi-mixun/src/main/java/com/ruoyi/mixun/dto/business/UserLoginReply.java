package com.ruoyi.mixun.dto.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@ApiModel
@Data
@NoArgsConstructor
@ToString
public class UserLoginReply implements Serializable {
    private static final long serialVersionUID = -6791332954862165431L;
    @ApiModelProperty("登录UID")
    private Long uid;
    @ApiModelProperty("登录token")
    private String token;
    @ApiModelProperty("昵称")
    private String nickname;
    @ApiModelProperty("头像")
    private String avatar;
    @ApiModelProperty("新注册标记(1-代表新注册)")
    private Integer regFlag;
    @ApiModelProperty(value = "是否充值过 0-未充值 1-已充值")
    private Integer paid;
    @ApiModelProperty(value = "用户openId")
    private String openId;
    @ApiModelProperty(value = "用户信息状态")
    private Integer status;

}
