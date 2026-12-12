package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class AlipayNotBindingException extends ServiceException {
    private static final long serialVersionUID = -513058050228683727L;

    public AlipayNotBindingException() {
        super(ResultStatusEnum.ALIPAY_NOT_BINDING);
    }
}
