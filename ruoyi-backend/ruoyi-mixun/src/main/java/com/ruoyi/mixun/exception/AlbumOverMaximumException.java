package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class AlbumOverMaximumException extends ServiceException {
    public AlbumOverMaximumException() {
        super(ResultStatusEnum.USER_ALBUM_OVER_MAXIMUM);
    }
}
