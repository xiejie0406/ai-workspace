package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class IdPageParam extends PageParamRequest{

    @ApiModelProperty(value = "id")
    private Long id;

    private String name;

}
