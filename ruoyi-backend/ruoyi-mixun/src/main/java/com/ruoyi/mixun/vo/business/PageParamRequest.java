package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

/**
 * @Author: 
 * @Description: 
 * @Date: 2022/8/20 11:48
 */
@ApiModel
@Data
public class PageParamRequest {
    @ApiModelProperty(value = "分页参数：页码",required = true)
    @Positive(message = "页码必须大于0")
    @Min(value = 1, message = "非法参数")
    private Integer page;
    @ApiModelProperty(value = "分页参数：每页记录数", required = true)
    @Positive(message = "分页记录数必须大于0")
    @Max(value = 100, message = "非法参数")
    @Min(value = 1, message = "非法参数")
    private Integer size;

    @ApiModelProperty("分页参数：上一次获取数据的最小id")
    private Long minId;
    @ApiModelProperty("分页参数：上一次获取数据的最大id")
    private Long maxId;
    // 页码下限
    private static final Integer PAGE_MIN_THRESHOLD = 1;
    // 每页记录数下限
    private static final Integer SIZE_MIN_THRESHOLD = 1;
    // 每页记录数上限
    private static final Integer SIZE_MAX_THRESHOLD = 20;
    // 最小、最大ID限制
    private static final Long MIN_ID_THRESHOLD = 0L;
    private static final Long MAX_ID_THRESHOLD = 0L;

    public PageParamRequest() {
        this.page = PAGE_MIN_THRESHOLD;
        this.size = SIZE_MAX_THRESHOLD;
    }
}
