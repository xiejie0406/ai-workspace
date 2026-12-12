package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class FollowDuplicationException extends ServiceException {

    private static final long serialVersionUID = -197369225099049043L;

    public FollowDuplicationException() {
        super(ResultStatusEnum.FOLLOW_DUPLICATION_ERROR);
    }
}
