package com.ruoyi.mixun.common.exception;

import com.ruoyi.mixun.common.enums.IResponseEnum;
import lombok.Getter;

/**
 * <p>基础异常类，所有自定义异常类都需要继承本类</p>
 *
 * @author jyw
 * @date 2019 /5/2
 */
@Getter
public class BaseException extends RuntimeException {

    private static final long serialVersionUID = 14542212115L;

    /**
     * 返回码
     */
    protected IResponseEnum responseEnum;
    /**
     * 异常消息参数
     */
    protected Object[] args;

    /**
     * Instantiates a new Base exception.
     *
     * @param responseEnum the response enum
     */
    public BaseException(IResponseEnum responseEnum) {
        super(responseEnum.getMessage());
        this.responseEnum = responseEnum;
    }

    /**
     * Instantiates a new Base exception.
     *
     * @param code the code
     * @param msg  the msg
     */
    public BaseException(int code, String msg) {
        super(msg);
        this.responseEnum = new IResponseEnum() {
            @Override
            public int getCode() {
                return code;
            }

            @Override
            public String getMessage() {
                return msg;
            }
        };
    }

    public BaseException(int code, String msg, Object[] args) {
        super(msg);
        this.responseEnum = new IResponseEnum() {
            @Override
            public int getCode() {
                return code;
            }

            @Override
            public String getMessage() {
                return msg;
            }
        };
        this.args = args;
    }


    /**
     * Instantiates a new Base exception.
     *
     * @param responseEnum the response enum
     * @param args         the args
     * @param message      the message
     */
    public BaseException(IResponseEnum responseEnum, Object[] args, String message) {
        super(message);
        this.responseEnum = responseEnum;
        this.args = args;
    }

    /**
     * Instantiates a new Base exception.
     *
     * @param responseEnum the response enum
     * @param args         the args
     * @param message      the message
     * @param cause        the cause
     */
    public BaseException(IResponseEnum responseEnum, Object[] args, String message, Throwable cause) {
        super(message, cause);
        this.responseEnum = responseEnum;
        this.args = args;
    }

    /**
     * 避免对api异常进行昂贵且无用的堆栈跟踪
     */
//    @Override
//    public synchronized Throwable fillInStackTrace() {
//        return this;
//    }
}
