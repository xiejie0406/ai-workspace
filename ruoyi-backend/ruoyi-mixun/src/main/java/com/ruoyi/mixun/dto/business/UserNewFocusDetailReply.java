package com.ruoyi.mixun.dto.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * @Author: 
 * @Description: 
 * @Date: 2022/8/20 14:48
 */
@ApiModel
@Data
@NoArgsConstructor
@ToString
public class UserNewFocusDetailReply {

    @ApiModelProperty(value = "日期")
    private String dayTime;

    @ApiModelProperty(value = "新发布作品")
    private Integer Count;

    @ApiModelProperty(value = "新增粉丝数")
    private Integer fanNum;
}
