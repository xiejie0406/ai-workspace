package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.UserEnroll;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author sueyoung
 * @since 2022-09-28
 */
public interface UserEnrollDao extends IService<UserEnroll> {

    UserEnroll getByUid(Long uid);

    /**
     * 插入新签到消息
     *
     * @param userEnroll
     * @return
     */
    boolean insert(UserEnroll userEnroll);

    /**
     * 更新签到消息
     *
     * @param userEnroll
     * @param lastEnrollDate
     * @return
     */
    boolean update(UserEnroll userEnroll, String lastEnrollDate);
}
