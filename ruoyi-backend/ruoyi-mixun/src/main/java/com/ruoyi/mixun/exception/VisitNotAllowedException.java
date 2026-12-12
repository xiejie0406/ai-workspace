package com.ruoyi.mixun.exception;

import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class VisitNotAllowedException extends ServiceException {

    private static final long serialVersionUID = 3738261824705971286L;

    public VisitNotAllowedException() {
        super(ResultStatusEnum.VISIT_NOT_ALLOWED);
    }
}
