package com.ruoyi.mixun.exception;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;
import com.ruoyi.mixun.dto.business.UserPunishDTO;
import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.constant.OpFunctionType;

import java.util.Date;

public class OperationForbiddenException extends ServiceException {
    private static final long serialVersionUID = 588567558617007504L;

    private OpFunctionType opType;

    private String reason;
    private Integer punishLevel;
    private Long punishReasonConfigId;
    private String title;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    public OperationForbiddenException(OpFunctionType opType) {
        super(ResultStatusEnum.OPERATION_FORBIDDEN);
        this.opType = opType;
    }

    public OperationForbiddenException(OpFunctionType opType, ResultStatusEnum resultStatusEnum) {
        super(resultStatusEnum);
        this.opType = opType;
    }


    public OpFunctionType getOpType() {
        return opType;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Integer getPunishLevel() {
        return punishLevel;
    }

    public void setPunishLevel(Integer punishLevel) {
        this.punishLevel = punishLevel;
    }

    public Long getPunishReasonConfigId() {
        return punishReasonConfigId;
    }

    public void setPunishReasonConfigId(Long punishReasonConfigId) {
        this.punishReasonConfigId = punishReasonConfigId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Date getEndTime() {
        return endTime;
    }

    public void setEndTime(Date endTime) {
        this.endTime = endTime;
    }

    public void from(UserPunishDTO userPunishDTO) {
        this.title = userPunishDTO.getTitle();
        this.punishLevel = userPunishDTO.getPunishLevel();
        this.endTime = userPunishDTO.getEndTime();
        this.reason = userPunishDTO.getReason();
    }


}
