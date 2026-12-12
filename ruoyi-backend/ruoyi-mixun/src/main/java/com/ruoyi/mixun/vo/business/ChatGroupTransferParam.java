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
public class ChatGroupTransferParam {

    @ApiModelProperty(value = "群聊ID")
    @NotNull
    private Long groupId;

    @ApiModelProperty(value = "用户ID")
    private Long uid;


}
