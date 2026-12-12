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
public class EnrollReply {
    @ApiModelProperty(value = "连续签到天数")
    private Integer enrollDays;
    @ApiModelProperty(value = "本次签到奖励积分数")
    private Integer enrollAward;
}
