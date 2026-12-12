package com.ruoyi.medical.legacy.uniapp.entity;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.medical.legacy.model.base.BaseEntity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 
 * </p>
 *
 * @author xiejie
 * @since 2024-04-02
 */
@Getter
@Setter
  @ApiModel(value = "Nucleic对象", description = "")
public class Nucleic implements Serializable{


      @TableId(value = "id", type = IdType.AUTO)
      private Integer id;

      @ApiModelProperty("就诊人名称")
      private String name;

      @ApiModelProperty("身份证")
      private String idCard;

      @ApiModelProperty("手机号")
      private String phone;

      @ApiModelProperty("预约时间")
      @JsonFormat(pattern = "yyyy-MM-dd")
      private Date time;

      @ApiModelProperty("星期几")
      private String week;

      @ApiModelProperty("医院")
      private String hospital;

      @ApiModelProperty("地址")
      private String address;

      @ApiModelProperty("价格")
      private BigDecimal price;

      @ApiModelProperty("类型（大规模、常规）")
      private String type;

      @ApiModelProperty("是否取消")
      private Integer cancel;

      @ApiModelProperty("状态")
      private String status;

    private Long userId;


}
