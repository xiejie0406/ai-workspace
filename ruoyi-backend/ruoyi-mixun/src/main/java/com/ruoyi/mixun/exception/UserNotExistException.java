package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class UserNotExistException extends ServiceException {

    private static final long serialVersionUID = 7402479763831656757L;

    public UserNotExistException() {
        super(ResultStatusEnum.USER_NOT_EXIST);
    }

    public UserNotExistException(String message) {
        super(ResultStatusEnum.USER_NOT_EXIST.getCode(), message);
    }

}
