package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class VerificationCodeNotMatchException extends ServiceException {
    private static final long serialVersionUID = 213319887351006755L;

    public VerificationCodeNotMatchException() {
        super(ResultStatusEnum.VERIFICATION_CODE_NOT_MATCH);
    }
}
