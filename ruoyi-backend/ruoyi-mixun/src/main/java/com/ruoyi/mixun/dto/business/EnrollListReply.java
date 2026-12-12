package com.ruoyi.mixun.dto.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import jakarta.annotation.Nullable;
import java.util.List;

/**
 * @Author: 
 * @Description: 
 * @Date: 2022/8/20 14:48
 */
@ApiModel
@Data
@NoArgsConstructor
@ToString
public class EnrollListReply {
    @ApiModelProperty(value = "签到列表")
    List<EnrollInfo> enrollInfos;
    @ApiModelProperty(value = "连续签到天数")
    private Integer enrollDays;
    @ApiModelProperty(value = "累计奖励积分数")
    private Long totalEnrollAward;
    @ApiModelProperty(value = "最近一次签到日期,yyyyMMdd")
    @Nullable
    private String dateStr;

    @ApiModel
    @Data
    public static class EnrollInfo{
        @ApiModelProperty(value = "签到天数")
        private Integer day;
        @ApiModelProperty(value = "奖励")
        private Integer award;
    }
}
