package com.ruoyi.medical.legacy.medical.entity.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

@Data
public class Excel1Vo implements Serializable {

@ApiModelProperty("医生名称")
    private String name;

@ApiModelProperty("科目")
    private Long deptId;

@ApiModelProperty("医生简介")
    private String introduction;

private String deptName;

private String detail;

private String image;//缩略图
}
