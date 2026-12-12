package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class RandomChatInvalidStatusException extends ServiceException {
    private static final long serialVersionUID = 2357305834336588126L;

    public RandomChatInvalidStatusException(String message) {
        super(ResultStatusEnum.RANDOM_CHAT_INVALID_STATUS.getCode(), message);
    }
}
