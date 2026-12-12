package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.NearbyTalkGroup;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
public interface INearbyTalkGroupService extends IService<NearbyTalkGroup> {

    void delTalkGroup(Long id);
}
