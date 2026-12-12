package com.ruoyi.medical.legacy.medical.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.medical.legacy.model.base.BaseEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 *
 * </p>
 *
 * @author xiejie
 * @since 2024-03-19
 */
@Getter
@Setter
@TableName("doctor_info")
@ApiModel(value = "DoctorInfo对象", description = "")
public class DoctorInfo extends BaseEntity {

    //
    // @TableId(value = "id", type = IdType.AUTO)
    // private Long id;

@ApiModelProperty("医生名称")
    private String name;

@ApiModelProperty("科目")
    private Long deptId;

@ApiModelProperty("医生简介")
    private String introduction;

private String deptName;

private String detail;

private String image;//缩略图

    //      上班时间

@TableField(exist = false)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date scheduleStart;


    //      上班时间

@TableField(exist = false)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date scheduleEnd;



}
