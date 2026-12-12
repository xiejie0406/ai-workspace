package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class NearbyTalkLikeShareParam {

    @NotNull(message = "说说id不能为空")
    @ApiModelProperty(value = "说说id")
    private Long talkId;

    @NotNull(message = "操作类型不能为空")
    @ApiModelProperty(value = "操作类型 1点赞 2分享 3取消点赞")
    private Integer type;

}
