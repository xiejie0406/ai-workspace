package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;

@ApiModel
@Data
@NoArgsConstructor
public class ChatCircleSaveParam {


    @NotBlank(message = "圈子名称不能为空")
    @ApiModelProperty(value = "圈子名称")
    private String name;

    @ApiModelProperty(value = "圈子图标")
    private String icon;

    @ApiModelProperty(value = "圈子说明")
    private String description;


}
