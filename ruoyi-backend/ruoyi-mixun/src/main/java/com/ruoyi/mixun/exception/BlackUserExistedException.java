package com.ruoyi.mixun.exception;

import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class BlackUserExistedException extends ServiceException {
    private static final long serialVersionUID = -4606344587627814315L;

    public BlackUserExistedException() {
        super(ResultStatusEnum.BLACKLIST_USER_EXISTED);
    }
}
