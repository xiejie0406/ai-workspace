package com.ruoyi.mixun.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.Date;

@Data
@NoArgsConstructor
@ToString
public class WithdrawDetailDTO {
    private Long id;
    private Long uid;
    private Integer crystalAmount;
    private Integer rmbAmount;
    private String alipayAccount;
    private Integer withdrawStatus;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date withdrawTime;
    private String incomeSourceId;
    private String settlementCode;
    private String settlementDetailId;
    private Integer settlementStatus;
    private String settlementStatusTitle;
    private String payResultCode;
    private String payResultMsg;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;
    private Integer withdrawChannel;
}
