package com.ruoyi.mixun.exception;

import com.ruoyi.mixun.common.constant.ResultStatusEnum;
import org.apache.commons.lang3.StringUtils;

public class BalanceNotEnoughException extends CustomException {
    private static final long serialVersionUID = -1666558289161087637L;

    public BalanceNotEnoughException(String message) {
        super(ResultStatusEnum.BALANCE_NOT_ENOUGH.getCode(), StringUtils.isEmpty(message) ?
                ResultStatusEnum.BALANCE_NOT_ENOUGH.getMessage() : message);
    }
}
