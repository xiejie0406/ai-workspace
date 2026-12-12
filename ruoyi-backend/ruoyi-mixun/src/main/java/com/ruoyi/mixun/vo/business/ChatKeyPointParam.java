package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class ChatKeyPointParam {

    @NotNull(message = "消息id不能为空")
    @ApiModelProperty(value = "消息id")
    private String msgId;

    @NotNull
    @ApiModelProperty(value = "重点消息 1标记重点 0取消重点")
    private Integer keyPoint;

}
