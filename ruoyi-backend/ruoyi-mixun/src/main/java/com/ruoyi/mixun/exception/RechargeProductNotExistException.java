package com.ruoyi.mixun.exception;

import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class RechargeProductNotExistException extends ServiceException {
    private static final long serialVersionUID = -4275038802331937485L;

    public RechargeProductNotExistException() {
        super(ResultStatusEnum.RECHARGE_PRODUCT_NOT_EXIST);
    }
}
