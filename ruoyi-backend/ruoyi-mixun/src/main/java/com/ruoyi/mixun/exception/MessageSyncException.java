package com.ruoyi.mixun.exception;

import com.ruoyi.mixun.exception.ServiceException;

import static com.ruoyi.mixun.common.constant.ResultStatusEnum.MESSAGE_SYNC_FAIL;

public class MessageSyncException extends ServiceException {
    private static final long serialVersionUID = 3855271433879560573L;

    public MessageSyncException(String message) {
        super(MESSAGE_SYNC_FAIL.getCode(), message);
    }
}
