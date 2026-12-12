package com.ruoyi.medical.legacy.medical.entity;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.medical.legacy.model.base.BaseEntity;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import org.apache.poi.hpsf.Decimal;

/**
 * <p>
 * 
 * </p>
 *
 * @author xiejie
 * @since 2024-03-27
 */
@Getter
@Setter
  @ApiModel(value = "Appointment对象", description = "")
public class Appointment extends BaseEntity {



      private Integer status;


      private String name;
      @ApiModelProperty("就诊人id")
      private Long pid;
      private String imageUrl;
      private String price;


      private String applicablePeople;

      @ApiModelProperty("时间")
      @JsonFormat(pattern = "yyyy-MM-dd")
      private Date time;

      @ApiModelProperty("体检编号")
      private Long examinationId;

      @ApiModelProperty("支付状态")
      private String paymentStatus;

      @ApiModelProperty("用户id")
      private Long userId;




}
