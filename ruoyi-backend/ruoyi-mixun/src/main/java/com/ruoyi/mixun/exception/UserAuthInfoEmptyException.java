package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class UserAuthInfoEmptyException extends ServiceException {

    private static final long serialVersionUID = -3298374696278159322L;

    public UserAuthInfoEmptyException() {
        super(ResultStatusEnum.USER_AUTH_INFO_EMPTY);
    }
}
