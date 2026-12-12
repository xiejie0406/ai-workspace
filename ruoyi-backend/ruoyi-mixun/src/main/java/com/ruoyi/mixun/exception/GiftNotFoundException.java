package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;

import static com.ruoyi.mixun.common.constant.ResultStatusEnum.GIFT_NOT_FOUND;

public class GiftNotFoundException extends ServiceException {
    private static final long serialVersionUID = 6323169109755342539L;

    public GiftNotFoundException() {
        super(GIFT_NOT_FOUND);
    }
}
