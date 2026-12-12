package com.ruoyi.medical.legacy.medical.entity.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
public class AppointmentInfoVo implements Serializable {
    @ApiModelProperty("id")
    private Long id;

    @ApiModelProperty("患者id")
    private Long pId;

    @ApiModelProperty("医生id")
    private Long dId;

    @ApiModelProperty("状态")
    private Integer status;

    @ApiModelProperty("预约类型（普通门诊、专家门诊、急诊）")
    private String type;

    @ApiModelProperty("挂号费")
    private String money;




    private String name;
    private String number;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date time;




    private String doctor;
    private String dept;
    private String detail;
    private String introduction;
    private String image;


}
