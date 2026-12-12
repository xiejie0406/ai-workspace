package com.ruoyi.mixun.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@ApiModel
@Data
@NoArgsConstructor
public class ListAppDictionaryItemsParam implements Serializable {

    private static final long serialVersionUID = 8593261100547312584L;
    @ApiModelProperty("字典配置分组标识")
    private String group;
}
