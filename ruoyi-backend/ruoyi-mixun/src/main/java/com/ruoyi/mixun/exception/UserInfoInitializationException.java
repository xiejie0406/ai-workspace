package com.ruoyi.mixun.exception;


import org.apache.commons.lang3.StringUtils;
import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class UserInfoInitializationException extends ServiceException {
    private static final long serialVersionUID = 6635352207750505905L;

    public UserInfoInitializationException(String message) {
        super(ResultStatusEnum.USER_INFO_INIT_FAIL.getCode(),
                StringUtils.isEmpty(message) ? ResultStatusEnum.USER_INFO_INIT_FAIL.getMessage() : message);
    }
}
