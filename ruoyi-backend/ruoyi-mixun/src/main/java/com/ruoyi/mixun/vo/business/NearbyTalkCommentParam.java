package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class NearbyTalkCommentParam {


    @NotNull(message = "说说id不能为空")
    @ApiModelProperty(value = "说说id")
    private Long talkId;

    @NotNull(message = "引用评论ID不能为空")
    @ApiModelProperty(value = "引用评论ID，评论说说为0")
    private Long commentId;

    @ApiModelProperty(value = "评论内容不能为空")
    private String commentContent;


}
