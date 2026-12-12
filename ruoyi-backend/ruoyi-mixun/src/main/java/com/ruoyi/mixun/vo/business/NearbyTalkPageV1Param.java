package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class NearbyTalkPageV1Param extends PageParamRequest {

    @ApiModelProperty(value = "经度")
    private String longitude;

    @ApiModelProperty(value = "纬度")
    private String latitude;

    @ApiModelProperty(value = "排序方式 1按点赞数倒序 2按评论数倒序 不传默认按发布时间倒叙")
    private Integer sortType;

    @ApiModelProperty(value = "搜索内容")
    private String content;


}
