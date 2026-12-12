package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;

import static com.ruoyi.mixun.common.constant.ResultStatusEnum.VERSION_TOO_LOW;

public class VersionTooLowException extends ServiceException {

    public VersionTooLowException() {
        super(VERSION_TOO_LOW);
    }

}
