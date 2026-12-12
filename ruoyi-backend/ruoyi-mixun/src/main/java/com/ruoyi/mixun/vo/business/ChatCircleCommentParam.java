package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class ChatCircleCommentParam {


    @NotNull(message = "消息id不能为空")
    @ApiModelProperty(value = "消息id")
    private Long msgId;

    @NotNull(message = "引用评论ID不能为空")
    @ApiModelProperty(value = "引用评论ID，评论消息为0")
    private Long commentId;

    @ApiModelProperty(value = "评论内容不能为空")
    private String commentContent;

}
