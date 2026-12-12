package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class SexUnmodifiableException extends ServiceException {
    private static final long serialVersionUID = -6692646446880156731L;

    public SexUnmodifiableException() {
        super(ResultStatusEnum.SEX_UNMODIFIABLE);
    }
}
