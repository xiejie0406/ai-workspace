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
public class UserShareStatReply {

    @ApiModelProperty(value = "分享总人数")
    private Integer shareUserCount;

    @ApiModelProperty(value = "分享的收益积分")
    private Integer revenuePoints;

}
