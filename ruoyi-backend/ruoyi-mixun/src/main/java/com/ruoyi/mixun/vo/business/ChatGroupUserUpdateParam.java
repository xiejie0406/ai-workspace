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
public class ChatGroupUserUpdateParam {
    @ApiModelProperty("群聊ID")
    @NotNull
    private Long groupId;
    @ApiModelProperty("群备注")
    private String remark;
    @ApiModelProperty("用户在群聊中的昵称")
    private String nameInGroup;

}
