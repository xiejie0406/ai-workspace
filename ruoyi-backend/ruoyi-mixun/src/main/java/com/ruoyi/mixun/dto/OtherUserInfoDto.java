package com.ruoyi.mixun.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 对方用户信息
 */
@Data
public class OtherUserInfoDto implements Serializable {

    @ApiModelProperty("对象基本信息")
    private ApiUserInfoDTO userInfo;

//    @ApiModelProperty("对方扩展信息")
//    private String extInfo;

    @ApiModelProperty("是否被对方拉黑")
    private Boolean isInBlacklist;
    @ApiModelProperty("是否已关注")
    private Boolean isFollow;
    @ApiModelProperty("爱心值")
    private Integer intimacy;
    @ApiModelProperty("爱心等级")
    private Integer loveLevel;
    @ApiModelProperty("礼物墙亲密等级")
    private Integer intimacyLevel;

    @ApiModelProperty("用户相册列表")
    private List<String> albumImageUrls;

}
