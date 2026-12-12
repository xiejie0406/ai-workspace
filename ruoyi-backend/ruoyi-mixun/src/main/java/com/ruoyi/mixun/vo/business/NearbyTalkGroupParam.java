package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class NearbyTalkGroupParam {

    @ApiModelProperty("分组id")
    private Long id;

    @ApiModelProperty("分组名称")
    private String groupName;
}
