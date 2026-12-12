package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class NearbyTalkCommentDelParam {

    @NotNull(message = "评论id不能为空")
    @ApiModelProperty(value = "评论id")
    private Long id;

}
