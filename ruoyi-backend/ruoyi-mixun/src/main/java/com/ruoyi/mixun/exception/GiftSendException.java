package com.ruoyi.mixun.exception;

import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;
import org.apache.commons.lang3.StringUtils;

public class GiftSendException extends ServiceException {
    private static final long serialVersionUID = -357990231755749455L;

    public GiftSendException(String msg) {
        super(ResultStatusEnum.GIFT_SEND_FAIL.getCode(), StringUtils.isBlank(msg) ?
                ResultStatusEnum.GIFT_SEND_FAIL.getMessage() : msg);
    }

    public GiftSendException() {
        this(null);
    }

}
