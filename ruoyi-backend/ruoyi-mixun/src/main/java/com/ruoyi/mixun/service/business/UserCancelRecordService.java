package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.UserCancelRecord;

public interface UserCancelRecordService extends IService<UserCancelRecord> {
    /**
     * 提交账户注销申请
     *
     * @param uid
     * @return
     */
    Boolean submit(Long uid);

    /**
     * 取消账户注销申请
     *
     * @param uid
     * @return
     */
    Boolean cancel(Long uid);

    /**
     * 是否存在待审核的注销申请
     *
     * @param uid
     * @return
     */
    Boolean hasPendingRecord(Long uid);

    /**
     * 账号是否已被注销
     *
     * @param uid
     * @return
     */
    Boolean hasCanceled(Long uid);

    public UserCancelRecord getCancelRecord(Long uid);


    public Boolean isNeedAutoRevokeCancel(Long uid);
}
