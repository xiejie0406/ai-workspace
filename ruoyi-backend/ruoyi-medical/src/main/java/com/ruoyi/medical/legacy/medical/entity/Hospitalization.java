package com.ruoyi.medical.legacy.medical.entity;

import com.baomidou.mybatisplus.annotation.IdType;

import java.time.LocalDate;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p>
 *
 * </p>
 *
 * @author Wo
 * @since 2024-03-21
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class Hospitalization implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 住院ID, 主键
     */
    @TableId(value = "ohospitalization_id", type = IdType.AUTO)
    private Long ohospitalizationId;

    /**
     * 外键关联病人表
     */
    private Long opatientId;

    /**
     * 入院日期
     */
    private LocalDate oadmissionDate;

    /**
     * 出院日期
     */
    private LocalDate odischargeDate;

    /**
     * 床位号
     */
    private Long obedNumber;

    /**
     * 科室ID, 外键关联科室表
     */
    private String odepartmentId;

    /**
     * 主治医生ID, 外键关联医生表
     */
    private String odoctorId;

    @TableLogic  //逻辑删除 默认效果 0 没有删除 1 已经删除
    @TableField("is_deleted")
    private Integer isDeleted;


}
