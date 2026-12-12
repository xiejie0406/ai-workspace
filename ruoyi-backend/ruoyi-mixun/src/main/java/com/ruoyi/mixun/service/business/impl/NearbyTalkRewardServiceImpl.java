package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.NearbyTalkReward;
import com.ruoyi.mixun.mapper.NearbyTalkRewardMapper;
import com.ruoyi.mixun.service.business.INearbyTalkRewardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.NearbyTalkRewardServiceImpl")
public class NearbyTalkRewardServiceImpl extends ServiceImpl<NearbyTalkRewardMapper, NearbyTalkReward> implements INearbyTalkRewardService {

    @Autowired
    private NearbyTalkRewardMapper nearbyTalkRewardMapper;
    @Override
    public Integer getSumOfCoinAmount(Long talkId) {
        Integer sumOfCoinAmount = nearbyTalkRewardMapper.getSumOfCoinAmount(talkId);
        if (sumOfCoinAmount == null){
            return 0;
        }
        return sumOfCoinAmount;
    }


}
