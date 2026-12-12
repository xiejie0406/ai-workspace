package com.ruoyi.mixun.exception;

import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class InvalidMessageException extends ServiceException {

    private static final long serialVersionUID = -992295078397912626L;

    public InvalidMessageException(String message) {
        super(ResultStatusEnum.INVALID_MESSAGE.getCode(), message);
    }

    public InvalidMessageException() {
        super(ResultStatusEnum.INVALID_MESSAGE);
    }

}
