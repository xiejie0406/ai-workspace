package com.ruoyi.mixun.service.business.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.NearbyTalkGroup;
import com.ruoyi.mixun.model.NearbyTalkLikeShare;
import com.ruoyi.mixun.mapper.NearbyTalkGroupMapper;
import com.ruoyi.mixun.mapper.NearbyTalkLikeShareMapper;
import com.ruoyi.mixun.service.business.INearbyTalkGroupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.NearbyTalkGroupServiceImpl")
public class NearbyTalkGroupServiceImpl extends ServiceImpl<NearbyTalkGroupMapper, NearbyTalkGroup> implements INearbyTalkGroupService {
    @Autowired
    private NearbyTalkGroupMapper nearbyTalkGroupMapper;
    @Autowired
    private NearbyTalkLikeShareMapper nearbyTalkLikeShareMapper;

    @Override
    @com.ruoyi.mixun.integration.MixunTransactional
    public void delTalkGroup(Long id) {
        LambdaQueryWrapper<NearbyTalkGroup> groupLambdaQueryWrapper = new LambdaQueryWrapper<NearbyTalkGroup>()
                .eq(NearbyTalkGroup::getId, id);
        NearbyTalkGroup nearbyTalkGroup = nearbyTalkGroupMapper.selectOne(groupLambdaQueryWrapper);
        if (nearbyTalkGroup != null){
            if (nearbyTalkGroup.getTalkIds() != null){
                String talkIds = nearbyTalkGroup.getTalkIds();
                Long uid = nearbyTalkGroup.getUid();
                // 将 JSON 数组转换为 List<Long>
                List<Long> talkIdList = JSON.parseObject(talkIds, new TypeReference<List<Long>>() {});
                //删除点赞说说
                if (talkIdList != null && !talkIdList.isEmpty()) {
                    QueryWrapper<NearbyTalkLikeShare> talkLikeShareQueryWrapper = new QueryWrapper<NearbyTalkLikeShare>().in("talk_id", talkIdList).eq("uid", uid);
                    nearbyTalkLikeShareMapper.delete(talkLikeShareQueryWrapper);
                }
                // 删除分组
                nearbyTalkGroupMapper.delete(groupLambdaQueryWrapper);
            }else {
                nearbyTalkGroupMapper.delete(groupLambdaQueryWrapper);
            }
        }
    }
}
