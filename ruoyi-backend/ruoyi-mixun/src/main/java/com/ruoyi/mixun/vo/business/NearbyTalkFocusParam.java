package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class NearbyTalkFocusParam extends PageParamRequest{


    @ApiModelProperty(value = "搜索内容")
    private String content;

    @ApiModelProperty(value = "排序方式 1按点赞数倒序 2按评论数倒序 不传默认按发布时间倒叙")
    private Integer sortType;

    @ApiModelProperty("上一次查询的最小时间戳")
    private Long minTime;


}
