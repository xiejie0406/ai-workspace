package com.ruoyi.mixun.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.ruoyi.mixun.model.RechargeOrder;
import com.ruoyi.mixun.util.BuilderHelper;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;


/**
 * 用户充值记录（充值单）
 *
 * @author sueyoung
 * @since 2022-08-15
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
public class ApiRechargeOrderDto implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String rechargeId;

    private Long uid;

    private String productId;

    private String productName;

    private Integer productPrice;

    private Integer productType;

    private Integer coinAmount;

    private Integer cashbackCoinAmount;

    private Integer vipDays;

    private Integer rechargeAmount;

    private Integer rechargeChannel;

    private String rechargeIp;

    private Integer rechargeStatus;

    private String channelOrderNo;

    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    private LocalDateTime createAt;

    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    private LocalDateTime payTime;

    private String linkId;

    private String paySource;

    private Integer platType;

    private String miniAppId;

    private String miniAppName;

    private Long movieId;

    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    private LocalDateTime regTime;


    public static ApiRechargeOrderDto convert(RechargeOrder rechargeOrder) {
        return BuilderHelper.of(ApiRechargeOrderDto::new)
                .with(ApiRechargeOrderDto::setId, rechargeOrder.getId())
                .with(ApiRechargeOrderDto::setRechargeId, rechargeOrder.getRechargeId())
                .with(ApiRechargeOrderDto::setUid, rechargeOrder.getUid())
                .with(ApiRechargeOrderDto::setProductId, rechargeOrder.getProductId())
                .with(ApiRechargeOrderDto::setProductName, rechargeOrder.getProductName())
                .with(ApiRechargeOrderDto::setProductPrice, rechargeOrder.getProductPrice())
                .with(ApiRechargeOrderDto::setProductType, rechargeOrder.getProductType())
                .with(ApiRechargeOrderDto::setCoinAmount, rechargeOrder.getCoinAmount())
                .with(ApiRechargeOrderDto::setCashbackCoinAmount, rechargeOrder.getCashbackCoinAmount())
                .with(ApiRechargeOrderDto::setVipDays, rechargeOrder.getVipDays())
                .with(ApiRechargeOrderDto::setRechargeAmount, rechargeOrder.getRechargeAmount())
                .with(ApiRechargeOrderDto::setRechargeChannel, rechargeOrder.getRechargeChannel())
                .with(ApiRechargeOrderDto::setRechargeIp, rechargeOrder.getRechargeIp())
                .with(ApiRechargeOrderDto::setRechargeStatus, rechargeOrder.getRechargeStatus())
                .with(ApiRechargeOrderDto::setChannelOrderNo, rechargeOrder.getChannelOrderNo())
                .with(ApiRechargeOrderDto::setCreateAt, rechargeOrder.getCreateAt())
                .with(ApiRechargeOrderDto::setPayTime, rechargeOrder.getPayTime())
                .with(ApiRechargeOrderDto::setLinkId, rechargeOrder.getLinkId())
                .with(ApiRechargeOrderDto::setPaySource, rechargeOrder.getPaySource())
                .with(ApiRechargeOrderDto::setPlatType, rechargeOrder.getPlatType())
                .with(ApiRechargeOrderDto::setMiniAppId, rechargeOrder.getMiniAppId())
                //.with(ApiRechargeOrderDto::setMiniAppName)
                .with(ApiRechargeOrderDto::setMovieId, rechargeOrder.getMovieId())
                //.with(ApiRechargeOrderDto::setRegTime)
                .build();
    }
}
