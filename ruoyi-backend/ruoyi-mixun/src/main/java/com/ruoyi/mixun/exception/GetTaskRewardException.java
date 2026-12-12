package com.ruoyi.mixun.exception;

import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class GetTaskRewardException extends ServiceException {

    private static final long serialVersionUID = -4486633319443521738L;

    public GetTaskRewardException() {
        super(ResultStatusEnum.TASK_CAN_NOT_GET_REWAED);
    }

    public GetTaskRewardException(String message) {
        super(ResultStatusEnum.TASK_CAN_NOT_GET_REWAED.getCode(), message);
    }

}
