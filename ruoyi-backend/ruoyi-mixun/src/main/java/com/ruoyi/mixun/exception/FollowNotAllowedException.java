package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class FollowNotAllowedException extends ServiceException {
    private static final long serialVersionUID = -2661948199112342637L;

    public FollowNotAllowedException() {
        super(ResultStatusEnum.FOLLOW_NOT_ALLOWED);
    }
}
