package com.ruoyi.mixun.admin.service.business.impl;

import com.ruoyi.mixun.admin.service.business.INearbyTalkLikeShareService;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.NearbyTalkLikeShare;
import com.ruoyi.mixun.mapper.NearbyTalkLikeShareMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 点赞分享Service业务层处理
 *
 * @author ruoyi
 * @date 2023-07-29
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.NearbyTalkLikeShareServiceImpl")
public class NearbyTalkLikeShareServiceImpl implements INearbyTalkLikeShareService {
    @Autowired
    private NearbyTalkLikeShareMapper nearbyTalkLikeShareMapper;

    /**
     * 查询点赞分享
     *
     * @param id 点赞分享主键
     * @return 点赞分享
     */
    @Override
    public NearbyTalkLikeShare selectNearbyTalkLikeShareById(Long id) {
        return nearbyTalkLikeShareMapper.selectNearbyTalkLikeShareById(id);
    }

    /**
     * 查询点赞分享列表
     *
     * @param nearbyTalkLikeShare 点赞分享
     * @return 点赞分享
     */
    @Override
    public List<NearbyTalkLikeShare> selectNearbyTalkLikeShareList(NearbyTalkLikeShare nearbyTalkLikeShare) {
        return nearbyTalkLikeShareMapper.selectNearbyTalkLikeShareList(nearbyTalkLikeShare);
    }

    /**
     * 新增点赞分享
     *
     * @param nearbyTalkLikeShare 点赞分享
     * @return 结果
     */
    @Override
    public int insertNearbyTalkLikeShare(NearbyTalkLikeShare nearbyTalkLikeShare) {
        nearbyTalkLikeShare.setCreateTime(DateUtils.getNowDate());
        return nearbyTalkLikeShareMapper.insertNearbyTalkLikeShare(nearbyTalkLikeShare);
    }

    /**
     * 修改点赞分享
     *
     * @param nearbyTalkLikeShare 点赞分享
     * @return 结果
     */
    @Override
    public int updateNearbyTalkLikeShare(NearbyTalkLikeShare nearbyTalkLikeShare) {
        return nearbyTalkLikeShareMapper.updateNearbyTalkLikeShare(nearbyTalkLikeShare);
    }

    /**
     * 批量删除点赞分享
     *
     * @param ids 需要删除的点赞分享主键
     * @return 结果
     */
    @Override
    public int deleteNearbyTalkLikeShareByIds(Long[] ids) {
        return nearbyTalkLikeShareMapper.deleteNearbyTalkLikeShareByIds(ids);
    }

    /**
     * 删除点赞分享信息
     *
     * @param id 点赞分享主键
     * @return 结果
     */
    @Override
    public int deleteNearbyTalkLikeShareById(Long id) {
        return nearbyTalkLikeShareMapper.deleteNearbyTalkLikeShareById(id);
    }
}
