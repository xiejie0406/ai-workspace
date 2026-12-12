package com.ruoyi.medical.legacy.medical.entity.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

@Data
@ApiModel("住院信息查询")
public class HospitalizationVo {
    @ApiModelProperty(value = "出院日期")
    @org.springframework.format.annotation.DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date odischargeDate;
    @ApiModelProperty(value = "住院日期")
    @org.springframework.format.annotation.DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date oadmissionDate;
    @ApiModelProperty(value = "病人id")
    private Long opatientId;
}
