package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class LeaveMessageParam {

    @NotNull(message = "说说id不能为空")
    @ApiModelProperty(value = "说说id")
    private Long id;

    @ApiModelProperty(value = "留言内容或者回复内容")
    private String leaveMessage;
}
