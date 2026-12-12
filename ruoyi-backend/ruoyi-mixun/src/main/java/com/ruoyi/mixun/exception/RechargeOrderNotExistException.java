package com.ruoyi.mixun.exception;

import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class RechargeOrderNotExistException extends ServiceException {
    public RechargeOrderNotExistException() {
        super(ResultStatusEnum.RECHARGE_ORDER_NOT_EXIST);
    }
}
