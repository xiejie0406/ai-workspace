package com.ruoyi.mixun.exception;

import com.ruoyi.mixun.common.constant.ResultStatusEnum;
import com.ruoyi.mixun.dto.ApiRechargeOrderDto;
import lombok.Getter;

/**
 * @Author: 
 * @Description: com.ruoyi.mixun.shortmovieapi.exception
 * @Date: 2022/12/23 11:41
 */
@Getter
public class OrderException extends ServiceException {

    private static final long serialVersionUID = 3707418953549757148L;
    private final ApiRechargeOrderDto rechargeOrderDto;

    public OrderException(Integer code, String message, ApiRechargeOrderDto rechargeOrderDto) {
        super(code, message);
        this.rechargeOrderDto = rechargeOrderDto;
    }

    public OrderException(Integer code, String message) {
        super(code, message);
        this.rechargeOrderDto = null;
    }

    public OrderException(ResultStatusEnum resultStatusEnum, ApiRechargeOrderDto rechargeOrderDto) {
        super(resultStatusEnum);
        this.rechargeOrderDto = rechargeOrderDto;
    }

    public OrderException(ResultStatusEnum resultStatusEnum) {
        super(resultStatusEnum);
        this.rechargeOrderDto = null;
    }
}
