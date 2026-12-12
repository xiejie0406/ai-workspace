package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class IdCardAndSexNotMatchException extends ServiceException {

    private static final long serialVersionUID = -4758042535659375637L;

    public IdCardAndSexNotMatchException() {
        super(ResultStatusEnum.ID_CARD_SEX_NOT_MATCH);
    }

}
