package com.ruoyi.medical.legacy.uniapp.entity;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.medical.legacy.model.base.BaseEntity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;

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
 * @since 2024-04-02
 */
@Getter
@Setter
  @ApiModel(value = "Xinguan对象", description = "")
public class Xinguan{


      @TableId(value = "id", type = IdType.AUTO)
      private Long id;

      @ApiModelProperty("姓名")
      private String name;

      @ApiModelProperty("手机号")
      // 标识按文本保存，避免前导零丢失及18位证件在JS中的精度损失。
      private String phone;

      @ApiModelProperty("预约时间")
      @JsonFormat(pattern = "yyyy-MM-dd")
      private Date time;

      @ApiModelProperty("地址")
      private String address;

      @ApiModelProperty("预约人群类型")
      private String crowdCategory;

      @ApiModelProperty("身份证")
      private String idCard;

      @ApiModelProperty("具体时间段")
      private String timePeriod;

      @ApiModelProperty("详细地址")
      private String deAddress;

      @ApiModelProperty("医院")
      private String hospital;

    private Long userId;

    private Integer cancel;


}
