package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class RegisterLimitationException extends ServiceException {

    private static final long serialVersionUID = -7142103975399727061L;

    public RegisterLimitationException() {
        super(ResultStatusEnum.REG_LIMIT);
    }

    public RegisterLimitationException(String message) {
        super(ResultStatusEnum.REG_LIMIT.getCode(), message);
    }

}
