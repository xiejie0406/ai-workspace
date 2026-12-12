package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.common.constant.ResultStatusEnum;
import com.ruoyi.mixun.dto.ApiRechargeOrderDto;

public class RechargeOrderCreateFailException extends OrderException {
    private static final long serialVersionUID = 6328208838746534400L;

    public RechargeOrderCreateFailException(ApiRechargeOrderDto rechargeOrderDto) {
        super(ResultStatusEnum.RECHARGE_ORDER_CREATE_FAIL, rechargeOrderDto);
    }

    public RechargeOrderCreateFailException(int code, String message) {
        super(code, message);
    }
}
