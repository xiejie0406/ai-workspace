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
public class ChatMsgLikeParam extends PageParamRequest {

    @NotBlank(message = "消息id不能为空")
    @ApiModelProperty(value = "消息id")
    private String msgId;

}
