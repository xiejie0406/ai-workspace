package com.ruoyi.medical.legacy.medical.entity;

import java.time.LocalDate;
import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * <p>
 *
 * </p>
 *
 * @author Wo
 * @since 2024-03-21
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class Patient implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 病人ID, 主键
     */
    @TableId(type = IdType.AUTO)
    private Long opatientId;

    /**
     * 病人姓名
     */
    private String opatientName;

    /**
     * (性别
     */
    private Integer ogender;

    /**
     * 出生日期
     */
    private LocalDate odateOfBirth;

    /**
     * 联系电话
     */
    private String ocontactNumber;

    /**
     * 用户id
     */
    private Long id;


    private String idCard;

    @TableLogic  //逻辑删除 默认效果 0 没有删除 1 已经删除
    @TableField("is_deleted")
    private Integer isDeleted;


    public Patient(String opatientName, Integer ogender, String ocontactNumber, String idCard, Long currentId) {
        this.opatientName = opatientName;
        this.ogender = ogender;
        this.ocontactNumber = ocontactNumber;
        this.idCard = idCard;
        this.id = currentId;
    }
}
