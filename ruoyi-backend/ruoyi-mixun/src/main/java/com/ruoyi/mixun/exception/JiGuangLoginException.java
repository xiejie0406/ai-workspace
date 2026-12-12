package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class JiGuangLoginException extends ServiceException {

    private static final long serialVersionUID = -6582154975108919652L;

    public JiGuangLoginException(String message) {
        super(ResultStatusEnum.JIGUANG_LOGIN_FAIL.getCode(), message);
    }

}
