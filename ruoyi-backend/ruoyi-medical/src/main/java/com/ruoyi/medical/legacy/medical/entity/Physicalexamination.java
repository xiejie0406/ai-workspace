package com.ruoyi.medical.legacy.medical.entity;
import com.ruoyi.medical.legacy.model.base.BaseEntity;

import java.io.Serializable;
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
 * @since 2024-03-27
 */
@Getter
@Setter
  @ApiModel(value = "Physicalexamination对象", description = "")
public class Physicalexamination extends BaseEntity {


//      @ApiModelProperty("编号")
//      private Long id;
      @ApiModelProperty("详情")
      private String detail;

      @ApiModelProperty("类型")
      private String type;

      @ApiModelProperty("价格")
      private Double price;

      @ApiModelProperty("已约数量")
      private Integer reservedQuantity;

      @ApiModelProperty("图片地址")
      private String imageUrl;

      @ApiModelProperty("描述")
      private String description;

      @ApiModelProperty("标题")
      private String title;

      @ApiModelProperty("适用人群")
      private String applicablePeople;





}
