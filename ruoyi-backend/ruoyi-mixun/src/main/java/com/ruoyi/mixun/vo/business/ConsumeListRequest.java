package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * @Author: 
 * @Description: 
 * @Date: 2022/8/22 13:59
 */
@ApiModel
@Data
@NoArgsConstructor
@ToString
public class ConsumeListRequest extends PageParamRequest{

    @ApiModelProperty(value = "流水类型：1-支出, 2-收入 3提现 不传查询全部")
    private Integer logType;
}
