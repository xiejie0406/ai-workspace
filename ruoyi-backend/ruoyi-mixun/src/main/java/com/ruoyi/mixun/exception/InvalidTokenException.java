package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class InvalidTokenException extends ServiceException {
    private static final long serialVersionUID = 5393690667047411425L;

    public InvalidTokenException() {
        super(ResultStatusEnum.INVALID_TOKEN);
    }
}
