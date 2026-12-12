package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.NearbyTalkReward;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
public interface NearbyTalkRewardMapper extends BaseMapper<NearbyTalkReward> {

    /**
     * 获取某条说说的打赏总额
     * @param talkId
     * @return
     */
    @Select("select sum(coin_amount) from w_nearby_talk_reward where talk_id = #{talkId}")
    Integer getSumOfCoinAmount(Long talkId);
}
