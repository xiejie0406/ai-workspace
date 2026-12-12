package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class InvalidRongCloudSignatureException extends ServiceException {
    public InvalidRongCloudSignatureException() {
        super(ResultStatusEnum.RONGCLOUD_INVALID_SIGNATURE);
    }
}
