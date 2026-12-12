package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class ChatGroupParam {

    @NotNull(message = "房间id不能为空")
    @ApiModelProperty(value = "房间id")
    private Integer groupId;

}
