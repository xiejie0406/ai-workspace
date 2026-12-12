package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class ChatGroupMsgPageParam extends PageParamRequest {

//    @NotBlank(message = "经度不能为空")
//    @ApiModelProperty(value = "经度")
//    private String longitude;

//    @NotBlank(message = "纬度不能为空")
//    @ApiModelProperty(value = "纬度")
//    private String latitude;

    @NotNull(message = "聊天空间ID")
    @ApiModelProperty(value = "聊天空间ID")
    private Long groupId;

    @ApiModelProperty(value = "聊天类型：1私聊 2群聊 3广播 4圈子聊")
    private Long chatType;

//    @ApiModelProperty(value = "搜类型：1日期  2群成员  3图片、视频查找")
//    private Long searchType;

    @ApiModelProperty(value = "聊天消息id")
    private Long msgId;


    @ApiModelProperty(value = "是否查询全部 1是 默认查3天")
    private Integer queryAll;

}
