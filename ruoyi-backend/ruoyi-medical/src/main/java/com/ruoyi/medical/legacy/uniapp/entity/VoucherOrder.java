package com.ruoyi.medical.legacy.uniapp.entity;
import com.ruoyi.medical.legacy.model.base.BaseEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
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
 * @since 2024-04-04
 */
@Getter
@Setter
  @TableName("tb_voucher_order")
@ApiModel(value = "VoucherOrder对象", description = "")
public class VoucherOrder{


      @ApiModelProperty("主键")
        private Long id;

      @ApiModelProperty("下单的用户id")
      private Long userId;

      @ApiModelProperty("购买的代金券id")
      private Long voucherId;

      @ApiModelProperty("支付方式 1：余额支付；2：支付宝；3：微信")
      private Integer payType;

      @ApiModelProperty("订单状态，1：未支付；2：已支付；3：已核销；4：已取消；5：退款中；6：已退款")
      private Integer status;

      @ApiModelProperty("下单时间")
      private LocalDateTime createTime;

      @ApiModelProperty("支付时间")
      private LocalDateTime payTime;

      @ApiModelProperty("核销时间")
      private LocalDateTime useTime;

      @ApiModelProperty("退款时间")
      private LocalDateTime refundTime;

      @ApiModelProperty("更新时间")
      private LocalDateTime updateTime;


}
