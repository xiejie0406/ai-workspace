package com.ruoyi.mixun.exception;

import com.ruoyi.mixun.common.constant.ResultStatusEnum;
import com.ruoyi.mixun.dto.ApiRechargeOrderDto;
import org.apache.commons.lang3.StringUtils;

public class WxUserApiException extends OrderException {
    private static final long serialVersionUID = 4110570281620072837L;

    public WxUserApiException(String message) {
        super(ResultStatusEnum.WX_USER_API_ERROR.getCode(),
                StringUtils.isEmpty(message) ? ResultStatusEnum.WX_USER_API_ERROR.getMessage() : message);
    }

    public WxUserApiException(String message, ApiRechargeOrderDto rechargeOrderDto) {
        super(ResultStatusEnum.WX_USER_API_ERROR.getCode(),
                StringUtils.isEmpty(message) ? ResultStatusEnum.WX_USER_API_ERROR.getMessage() : message, rechargeOrderDto);
    }

}
