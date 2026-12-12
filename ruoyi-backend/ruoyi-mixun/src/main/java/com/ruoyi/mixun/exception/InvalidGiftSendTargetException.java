package com.ruoyi.mixun.exception;

import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class InvalidGiftSendTargetException extends ServiceException {
    private static final long serialVersionUID = -7458489557068292202L;

    public InvalidGiftSendTargetException() {
        super(ResultStatusEnum.INVALID_GIFT_SEND_TARGET);
    }

    public InvalidGiftSendTargetException(String message) {
        super(ResultStatusEnum.INVALID_GIFT_SEND_TARGET.getCode(), message);
    }
}
