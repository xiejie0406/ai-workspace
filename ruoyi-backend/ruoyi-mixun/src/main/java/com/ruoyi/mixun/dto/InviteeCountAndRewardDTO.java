package com.ruoyi.mixun.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@ApiModel
public class InviteeCountAndRewardDTO implements Serializable {
    private static final long serialVersionUID = 148907021669064498L;
    @ApiModelProperty(value = "邀请总人数" )
    private Long count;
    @ApiModelProperty(value = "邀请可提现积分" )
    private String rewards;
}
