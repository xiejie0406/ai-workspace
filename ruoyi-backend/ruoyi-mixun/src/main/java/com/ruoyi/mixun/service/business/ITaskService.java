package com.ruoyi.mixun.service.business;

import com.ruoyi.mixun.dto.business.EnrollListReply;
import com.ruoyi.mixun.dto.business.EnrollReply;
import org.springframework.transaction.annotation.Transactional;

/**
 * @Author:
 * @Description: com.ruoyi.mixun.shortmovieapi.service.task
 * @Date: 2022/8/20 14:50
 */
public interface ITaskService {

    /**
     * 签到列表
     *
     * @param uid
     * @param mpAppid
     * @return
     */
    EnrollListReply getEnrollList(Long uid, String mpAppid);

    /**
     * 签到
     *
     * @param uid
     * @return
     */
    @com.ruoyi.mixun.integration.MixunTransactional
    EnrollReply enroll(Long uid);

    EnrollReply enrollV2(Long uid);
}
