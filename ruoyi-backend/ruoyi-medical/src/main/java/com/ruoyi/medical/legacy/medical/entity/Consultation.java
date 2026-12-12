package com.ruoyi.medical.legacy.medical.entity;

import java.io.Serializable;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.fasterxml.jackson.annotation.JsonFormat;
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
public class Consultation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 记录ID, 主键
     */
    @TableId(type = IdType.AUTO)
    private Long recordId;

    /**
     * 用户ID, 外键关联用户表
     */
    private Long userId;

    /**
     * 医生ID, 外键关联医生表
     */
    private Long doctorId;

    /**
     * 咨询日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date consultationDate;

    /**
     * 咨询图片
     */
    private String consultationImg;

    /**
     * 咨询内容
     */
    private String consultationContent;

    /**
     * 医生回复内容
     */
    private String responseContent;


    @TableLogic  //逻辑删除 默认效果 0 没有删除 1 已经删除
    @TableField("is_deleted")
    private Integer isDeleted;


}
