package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class GroupNoticeAddParam {

    /** 群ID */
    @NotNull
    @ApiModelProperty(value = "群ID")
    private Long groupId;

    /** 公告标题 */
    @ApiModelProperty(value = "公告标题")
    private String noticeTitle;


    @ApiModelProperty(value = "公告图片，多张图片逗号隔开")
    private String img;

    /** 公告内容 */
    @ApiModelProperty(value = "公告内容")
    private String noticeContent;

}
