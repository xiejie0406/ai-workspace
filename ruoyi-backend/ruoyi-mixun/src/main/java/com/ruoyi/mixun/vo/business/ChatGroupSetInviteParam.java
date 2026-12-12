package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatGroupSetInviteParam {

    @ApiModelProperty(value = "群聊ID")
    @NotNull
    private Long id;

    @ApiModelProperty(value = "允许群成员邀请用户 0-允许 1-不允许")
    private Integer allowInvite;


}
