package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class DeviceExistException extends ServiceException {
    private static final long serialVersionUID = -7911565217410806045L;

    public DeviceExistException() {
        super(ResultStatusEnum.DEVICE_EXIST);
    }
}
