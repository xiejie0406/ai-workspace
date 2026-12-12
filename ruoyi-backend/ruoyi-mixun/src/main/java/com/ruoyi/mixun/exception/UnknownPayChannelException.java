package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class UnknownPayChannelException extends ServiceException {
    public UnknownPayChannelException() {
        super(ResultStatusEnum.UNKNOWN_PAY_CHANNEL);
    }
}
