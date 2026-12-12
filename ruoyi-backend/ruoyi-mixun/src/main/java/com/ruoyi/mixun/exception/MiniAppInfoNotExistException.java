package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.common.constant.ResultStatusEnum;
import com.ruoyi.mixun.dto.ApiRechargeOrderDto;

public class MiniAppInfoNotExistException extends OrderException {

    private static final long serialVersionUID = -1951215706692539764L;

    public MiniAppInfoNotExistException() {
        super(ResultStatusEnum.MINI_APP_INFO_NOT_EXIST);
    }

    public MiniAppInfoNotExistException(ApiRechargeOrderDto rechargeOrderDto) {
        super(ResultStatusEnum.MINI_APP_INFO_NOT_EXIST, rechargeOrderDto);
    }

    public MiniAppInfoNotExistException(String message) {
        super(ResultStatusEnum.MINI_APP_INFO_NOT_EXIST.getCode(), message);
    }

}
