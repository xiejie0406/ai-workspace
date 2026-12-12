package com.ruoyi.medical.legacy.medical.entity.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ConsultationVo {

    /**
     * 用户ID, 外键关联用户表
     */
    @ApiModelProperty(value = "用户ID")
    private Long userId;

    /**
     * 医生ID, 外键关联医生表
     */
    @ApiModelProperty(value = "医生ID")
    private Long doctorId;

    /**
     * 咨询日期
     */
    @ApiModelProperty(value = "咨询日期")
    @org.springframework.format.annotation.DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate consultationDate;
}
