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
  @TableName("appointment_info")
@ApiModel(value = "AppointmentInfo对象", description = "")
public class AppointmentInfo extends BaseEntity {


      // @TableId(value = "id", type = IdType.AUTO)
      // private Long id;

      @ApiModelProperty("患者id")
      private Long pId;

      @ApiModelProperty("医生id")
      private Long dId;



      @ApiModelProperty("hpv_id")
      private Long hId;

      @ApiModelProperty("id")
      private Long userId;


      @ApiModelProperty("状态")
      private Integer status;

      @ApiModelProperty("预约类型（普通门诊、专家门诊、急诊）")
      private String type;

      // @ApiModelProperty("创建时间")
      // private LocalDateTime createTime;

      @ApiModelProperty("挂号费")
      private String money;

      private String name;
      private String number;
      @JsonFormat(pattern = "yyyy-MM-dd")
      private Date time;

      @TableField(exist = false)
      private String doctor;
      @TableField(exist = false)
      private String dept;

      @TableField(exist = false)
      private String introduction;





}
