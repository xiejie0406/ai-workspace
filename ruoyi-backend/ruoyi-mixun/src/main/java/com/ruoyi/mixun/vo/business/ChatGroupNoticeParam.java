package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class ChatGroupNoticeParam {

    @NotNull(message = "群公告不能为空")
    @ApiModelProperty(value = "群公告id")
    private Integer id;

    @ApiModelProperty(value = "群ID")
    private Long groupId;

}
