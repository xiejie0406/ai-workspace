package com.ruoyi.mixun.service.pay.dto;

import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;


@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
public class OrderQueryDto implements Serializable {

private static final long serialVersionUID = 1L;

    private String orderNo;
    private String channelOrderNo;
    private String openId;
    private String tradeState;//SUCCESS成功
    private String tradeStateDesc;
    private LocalDateTime payTime;
    private String appId;
    private String mchId;
}
