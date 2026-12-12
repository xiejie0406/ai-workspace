package com.ruoyi.mixun.admin.service.business.impl;

import java.util.List;

import com.ruoyi.mixun.admin.service.business.INearbyTalkCommentService;
import com.ruoyi.mixun.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.mixun.mapper.NearbyTalkCommentMapper;
import com.ruoyi.mixun.model.NearbyTalkComment;

/**
 * 说说评论Service业务层处理
 *
 * @author ruoyi
 * @date 2023-07-29
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.NearbyTalkCommentServiceImpl")
public class NearbyTalkCommentServiceImpl implements INearbyTalkCommentService
{
    @Autowired
    private NearbyTalkCommentMapper nearbyTalkCommentMapper;

    /**
     * 查询说说评论
     *
     * @param id 说说评论主键
     * @return 说说评论
     */
    @Override
    public NearbyTalkComment selectNearbyTalkCommentById(Long id)
    {
        return nearbyTalkCommentMapper.selectNearbyTalkCommentById(id);
    }

    /**
     * 查询说说评论列表
     *
     * @param nearbyTalkComment 说说评论
     * @return 说说评论
     */
    @Override
    public List<NearbyTalkComment> selectNearbyTalkCommentList(NearbyTalkComment nearbyTalkComment)
    {
        return nearbyTalkCommentMapper.selectNearbyTalkCommentList(nearbyTalkComment);
    }

    /**
     * 新增说说评论
     *
     * @param nearbyTalkComment 说说评论
     * @return 结果
     */
    @Override
    public int insertNearbyTalkComment(NearbyTalkComment nearbyTalkComment)
    {
        nearbyTalkComment.setCreateTime(DateUtils.getNowDate());
        return nearbyTalkCommentMapper.insertNearbyTalkComment(nearbyTalkComment);
    }

    /**
     * 修改说说评论
     *
     * @param nearbyTalkComment 说说评论
     * @return 结果
     */
    @Override
    public int updateNearbyTalkComment(NearbyTalkComment nearbyTalkComment)
    {
        return nearbyTalkCommentMapper.updateNearbyTalkComment(nearbyTalkComment);
    }

    /**
     * 批量删除说说评论
     *
     * @param ids 需要删除的说说评论主键
     * @return 结果
     */
    @Override
    public int deleteNearbyTalkCommentByIds(Long[] ids)
    {
        return nearbyTalkCommentMapper.deleteNearbyTalkCommentByIds(ids);
    }

    /**
     * 删除说说评论信息
     *
     * @param id 说说评论主键
     * @return 结果
     */
    @Override
    public int deleteNearbyTalkCommentById(Long id)
    {
        return nearbyTalkCommentMapper.deleteNearbyTalkCommentById(id);
    }
}
