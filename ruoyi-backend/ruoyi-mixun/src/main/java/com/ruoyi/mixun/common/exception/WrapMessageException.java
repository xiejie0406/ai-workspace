package com.ruoyi.mixun.common.exception;

/**
 * 只包装了 错误信息 的 {@link RuntimeException}.
 * 用于 {@link com.sprainkle.spring.cloud.advance.common.core.exception.assertion.Assert} 中用于包装自定义异常信息
 *
 * @author jyw
 * @date 2020 /6/20
 */
public class WrapMessageException extends RuntimeException {

    /**
     * Instantiates a new Wrap message exception.
     *
     * @param message the message
     */
    public WrapMessageException(String message) {
        super(message);
    }

    /**
     * Instantiates a new Wrap message exception.
     *
     * @param message the message
     * @param cause   the cause
     */
    public WrapMessageException(String message, Throwable cause) {
        super(message, cause);
    }

}
