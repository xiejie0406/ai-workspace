package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class WalletNotExistException extends ServiceException {
    public WalletNotExistException() {
        super(ResultStatusEnum.WALLET_NOT_EXIST);
    }
}
