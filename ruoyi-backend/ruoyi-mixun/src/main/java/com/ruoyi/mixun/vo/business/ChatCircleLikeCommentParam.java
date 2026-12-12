package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class ChatCircleLikeCommentParam {


    @NotNull(message = "引用评论ID不能为空")
    @ApiModelProperty(value = "引用评论ID，评论高赞消息为0")
    private Long commentId;

    @NotNull(message = "操作类型不能为空")
    @ApiModelProperty(value = "操作类型 1点赞 2分享 3取消点赞")
    private Integer type;

}
