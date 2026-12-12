package com.ruoyi.mixun.dto.business;

import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.model.UserSpouseConfig;
import com.ruoyi.mixun.model.UserWalletBalance;
import com.ruoyi.mixun.model.Userinfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;


@ApiModel
@Data
@NoArgsConstructor
@ToString
public class UserInfoReply {

    @ApiModelProperty(value = "用户信息")
    private User user;

    @ApiModelProperty(value = "用户资料 ")
    private Userinfo userinfo;

    @ApiModelProperty(value = "择偶条件 ")
    private UserSpouseConfig userSpouseConfig;

    @ApiModelProperty(value = "用户钱包 ")
    private UserWalletBalance userWalletBalance;


}
