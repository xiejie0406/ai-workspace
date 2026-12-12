package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class UnfollowNotAllowedException extends ServiceException {

    private static final long serialVersionUID = 6121960090208941805L;

    public UnfollowNotAllowedException() {
        super(ResultStatusEnum.UNFOLLOW_NOT_ALLOWED);
    }
}
