package com.ruoyi.mixun.chat.exception;

import com.ruoyi.mixun.chat.constant.ResultStatusEnum;

/**
 * 自定义异常，用于提示的，此异常不做钉钉提示
 *
 * @author ruoyi
 */
public class CustomException extends ServiceException {
    private static final long serialVersionUID = 1L;

    private Integer code;
    private String message;


    public CustomException(String message) {
        this.code = ResultStatusEnum.FAIL.getCode();
        this.message = message;
    }


    public CustomException(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    public CustomException(ResultStatusEnum resultStatusEnum, Throwable e) {
        super(resultStatusEnum, e);
        this.message = message;
    }

    @Override
    public String getMessage() {
        return message;
    }

    public Integer getCode() {
        return code;
    }
}
