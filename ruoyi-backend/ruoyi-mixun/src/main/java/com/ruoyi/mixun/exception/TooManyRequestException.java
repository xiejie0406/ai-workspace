package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class TooManyRequestException extends ServiceException {

    private static final long serialVersionUID = -1951215706692539765L;

    public TooManyRequestException() {
        super(ResultStatusEnum.TOO_MANY_REQUEST);
    }

    public TooManyRequestException(String message) {
        super(ResultStatusEnum.TOO_MANY_REQUEST.getCode(), message);
    }

}
