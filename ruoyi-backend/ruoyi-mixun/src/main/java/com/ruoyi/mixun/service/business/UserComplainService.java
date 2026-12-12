package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.UserComplainInfo;
import com.ruoyi.mixun.dto.business.UserComplainDTO;

public interface UserComplainService extends IService<UserComplainInfo> {


    Boolean complain(UserComplainDTO userComplainDTO);

    Boolean needSendComplainNotify(Long uid);

    /**
     * 返回被举报次数
     *
     * @param uid
     * @return
     */
    Long countReported(Long uid);

    /**
     * 举报次数
     *
     * @param uid
     * @return
     */
    Long countReport(Long uid);


}
