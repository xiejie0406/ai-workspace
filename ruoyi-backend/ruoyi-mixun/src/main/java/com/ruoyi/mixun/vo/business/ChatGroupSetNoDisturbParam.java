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
public class ChatGroupSetNoDisturbParam {

    @ApiModelProperty(value = "群聊ID")
    @NotNull
    private Long id;

    @ApiModelProperty(value = "免打扰 1开启 0关闭")
    private Integer noDisturb;


}
