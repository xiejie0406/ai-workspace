package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class ChatMsgGaoZanPageParam extends PageParamRequest {


    @NotNull(message = "聊天空间ID")
    @ApiModelProperty(value = "聊天空间ID")
    private Long groupId;

}
