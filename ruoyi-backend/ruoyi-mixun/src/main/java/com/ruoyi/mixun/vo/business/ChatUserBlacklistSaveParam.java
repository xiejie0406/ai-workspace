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
public class ChatUserBlacklistSaveParam {


    @NotNull(message = "联系uid不能为空")
    @ApiModelProperty(value = "联系uid")
    private Long relatedUid;

    @ApiModelProperty(value = "来源 圈子id")
    private String source;


}
