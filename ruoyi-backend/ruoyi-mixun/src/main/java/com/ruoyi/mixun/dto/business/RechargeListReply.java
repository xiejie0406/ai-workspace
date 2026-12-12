package com.ruoyi.mixun.dto.business;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @Author: 
 * @Description: 
 * @Date: 2022/8/22 10:57
 */
@ApiModel
@Data
@NoArgsConstructor
@ToString
public class RechargeListReply {

    @ApiModelProperty("充值信息")
    private List<RechargeInfo> rechargeInfos;

    @ApiModel
    @Data
    public static class RechargeInfo{
        @ApiModelProperty("充值名称")
        private String rechargeTitle;
        @ApiModelProperty("优惠名称")
        private String discountTitle;
        @ApiModelProperty("充值日期")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
        @JsonSerialize(using = LocalDateTimeSerializer.class)
        @JsonDeserialize(using = LocalDateTimeDeserializer.class)
        private LocalDateTime rechargeDate;
        @ApiModelProperty("支付金额")
        private String payAmount;
    }
}
