package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class EmoteParam {

    /** 群ID */
    @NotNull
    @ApiModelProperty(value = "表情包ID")
    private Long id;
}
