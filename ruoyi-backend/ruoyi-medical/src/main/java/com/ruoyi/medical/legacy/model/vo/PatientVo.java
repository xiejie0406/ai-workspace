package com.ruoyi.medical.legacy.model.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
public class PatientVo {
    @ApiModelProperty(value = "病人姓名")
    private String opatientName;
}
