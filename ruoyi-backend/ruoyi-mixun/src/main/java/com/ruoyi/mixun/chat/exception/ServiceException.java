package com.ruoyi.mixun.chat.exception;

import com.ruoyi.mixun.chat.constant.ResultStatusEnum;

public abstract class ServiceException extends RuntimeException {

    private static final long serialVersionUID = -4960812500539145497L;
    private Integer code;

    public ServiceException() {
    }


    public ServiceException(String message) {
        super(message);
    }

    public ServiceException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    public ServiceException(ResultStatusEnum resultStatusEnum) {
        super(resultStatusEnum.getMessage());
        this.code = resultStatusEnum.getCode();
    }

    public ServiceException(ResultStatusEnum resultStatusEnum, Throwable cause) {
        super(resultStatusEnum.getMessage(), cause);
        this.code = resultStatusEnum.getCode();
    }

    public Integer getCode() {
        return code;
    }

}
