package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.NearbyTalkReward;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
public interface INearbyTalkRewardService extends IService<NearbyTalkReward> {

    Integer getSumOfCoinAmount(Long id);
}
