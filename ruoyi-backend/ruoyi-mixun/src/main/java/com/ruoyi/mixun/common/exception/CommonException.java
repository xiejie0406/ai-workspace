package com.ruoyi.mixun.common.exception;

import com.ruoyi.mixun.common.enums.IResponseEnum;

/**
 * <p>通用业务异常</p>
 * <p>业务处理时，出现异常，可以抛出该异常</p>
 */
public class CommonException extends BaseException {

    private static final long serialVersionUID = 12564122030L;

    /**
     * Instantiates a new Common exception.
     *
     * @param responseEnum the response enum
     * @param args         the args
     * @param message      the message
     */
    public CommonException(IResponseEnum responseEnum, Object[] args, String message) {
        super(responseEnum, args, message);
    }

    /**
     * Instantiates a new Common exception.
     *
     * @param responseEnum the response enum
     * @param args         the args
     * @param message      the message
     * @param cause        the cause
     */
    public CommonException(IResponseEnum responseEnum, Object[] args, String message, Throwable cause) {
        super(responseEnum, args, message, cause);
    }
}
