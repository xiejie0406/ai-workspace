package com.ruoyi.mixun.dto.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@ApiModel
@NoArgsConstructor
public class FollowAttentionActivityDto {

    @ApiModelProperty("是否前三次关注")
    private Boolean firstThreeConcerns;


}
