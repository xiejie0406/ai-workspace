package com.ruoyi.mixun.common.exception;

import com.ruoyi.mixun.common.constant.Assert;
import com.ruoyi.mixun.common.enums.IResponseEnum;
import org.apache.commons.lang3.ArrayUtils;

import java.text.MessageFormat;

/**
 * <pre>
 *  异常断言基础接口
 * </pre>
 *
 * @author jyw
 * @date 2019 /5/2
 */
public interface BaseExceptionAssert<E extends BaseException> extends IResponseEnum, Assert<E> {
    /**
     * Gets message.
     *
     * @param args the args
     * @return the message
     */
    default String formatMessage(Object... args) {
        String msg = this.getMessage();
        if (ArrayUtils.isNotEmpty(args)) {
            msg = MessageFormat.format(this.getMessage(), args);
        }
        return msg;
    }
}
