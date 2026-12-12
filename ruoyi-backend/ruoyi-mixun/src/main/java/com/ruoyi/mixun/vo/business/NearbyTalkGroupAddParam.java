package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@ApiModel
@Data
@NoArgsConstructor
public class NearbyTalkGroupAddParam {

    @ApiModelProperty("分组id")
    private Long id;

    @ApiModelProperty("说说集合")
    private List<Long> talkIds;
}
