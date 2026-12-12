package com.ruoyi.mixun.exception;

import com.ruoyi.mixun.common.constant.ResultStatusEnum;
import org.apache.commons.lang3.StringUtils;

public class UserLoginException extends ServiceException {
    private static final long serialVersionUID = 4110570281620072837L;

    public UserLoginException(String message) {
        super(ResultStatusEnum.USER_LOGIN_ERROR.getCode(),
                StringUtils.isEmpty(message) ? ResultStatusEnum.USER_LOGIN_ERROR.getMessage() : message);
    }
}
