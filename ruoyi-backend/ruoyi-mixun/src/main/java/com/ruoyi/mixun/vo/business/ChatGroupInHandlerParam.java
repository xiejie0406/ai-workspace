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
public class ChatGroupInHandlerParam {
    @ApiModelProperty(value = "群聊ID")
    @NotNull(message = "群聊ID不能为空")
    private Long GroupId;
//    @ApiModelProperty(value = "进群方式 1-扫码")
//    private Integer way;

    @ApiModelProperty(value = "用户ID")
    @NotNull
    private Long inviteUid;

    @ApiModelProperty(value = "1 同意 2拒绝")
    private Integer handle;

}
