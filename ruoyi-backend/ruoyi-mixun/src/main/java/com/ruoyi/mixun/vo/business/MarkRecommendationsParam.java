package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class MarkRecommendationsParam {

    @ApiModelProperty(value = "1推荐、2附近、3关注 -")
    private Integer pageMarkup;

}
