package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class TokenGenerationFailException extends ServiceException {
    private static final long serialVersionUID = -4531127102781450035L;

    public TokenGenerationFailException() {
        super(ResultStatusEnum.TOKEN_GENERATION_FAIL);
    }
}
