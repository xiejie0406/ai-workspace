package com.ruoyi.medical.legacy.uniapp.entity;
import com.ruoyi.medical.legacy.model.base.BaseEntity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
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
 * @since 2024-04-03
 */
@Getter
@Setter
  @TableName("tb_voucher")
@ApiModel(value = "Voucher对象", description = "")
public class Voucher{


      @ApiModelProperty("主键")
        @TableId(value = "id", type = IdType.AUTO)
      private Long id;

      @ApiModelProperty("代金券副标题")
      private String subTitle;

      @ApiModelProperty("代金券标题")
      private String title;

      @ApiModelProperty("价格")
      private BigDecimal price;

      @ApiModelProperty("size")
      private Integer number;

      private Long userId;


}
