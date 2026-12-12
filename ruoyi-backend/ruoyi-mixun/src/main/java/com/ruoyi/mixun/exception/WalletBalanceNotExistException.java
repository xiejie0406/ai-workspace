package com.ruoyi.mixun.exception;

import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class WalletBalanceNotExistException extends ServiceException {
    public WalletBalanceNotExistException() {
        super(ResultStatusEnum.WALLET_BALANCE_NOT_EXIST);
    }
}
