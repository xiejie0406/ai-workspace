package com.ruoyi.mixun.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@ApiModel
@Data
@NoArgsConstructor
public class AppUpdateParam implements Serializable {

    private static final long serialVersionUID = -3969727220115186165L;
    @ApiModelProperty("当前的版本号")
    private Integer versionCode;

}
