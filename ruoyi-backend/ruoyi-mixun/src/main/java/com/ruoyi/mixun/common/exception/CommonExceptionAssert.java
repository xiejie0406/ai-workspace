package com.ruoyi.mixun.common.exception;

/**
 * <pre>
 *  通用异常断言
 * </pre>
 *
 * @author jyw
 * @date 2019 /5/2
 */
public interface CommonExceptionAssert extends BaseExceptionAssert<CommonException> {

    @Override
    default CommonException newException(Object... args) {
        return new CommonException(this, args, formatMessage(args));
    }

    @Override
    default CommonException newException(Throwable t, Object... args) {
        return new CommonException(this, args, t.getMessage(), t);
    }
}
