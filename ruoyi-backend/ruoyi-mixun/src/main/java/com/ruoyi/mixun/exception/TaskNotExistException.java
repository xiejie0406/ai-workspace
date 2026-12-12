package com.ruoyi.mixun.exception;

import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class TaskNotExistException extends ServiceException {

    private static final long serialVersionUID = 2064464771959998315L;

    public TaskNotExistException() {
        super(ResultStatusEnum.TASK_NOT_EXIST);
    }

    public TaskNotExistException(String message) {
        super(ResultStatusEnum.TASK_NOT_EXIST.getCode(), message);
    }

}
