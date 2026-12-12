package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@ApiModel
@Data
@NoArgsConstructor
public class NearbyTalkPageParam extends PageParamRequest{

    @ApiModelProperty(value = "对方uid")
    private Long uid;

    @ApiModelProperty(value = "搜索内容")
    private String content;

//    @ApiModelProperty(value = "手机号")
//    private String phone;
//
//    //    @NotBlank(message = "地区不能为空")
//    @ApiModelProperty(value = "密询号")
//    private String id;

//    @NotBlank(message = "地区不能为空")
    @ApiModelProperty(value = "当前地区")
    private String address;

    @ApiModelProperty(value = "排序方式 1按点赞数倒序 2按评论数倒序 不传默认按发布时间倒叙")
    private Integer sortType;

    @ApiModelProperty(value = "经度")
    private String longitude;

    @ApiModelProperty(value = "纬度")
    private String latitude;

    @ApiModelProperty(value = "说说id集合")
    private List<Long> idList;

}
