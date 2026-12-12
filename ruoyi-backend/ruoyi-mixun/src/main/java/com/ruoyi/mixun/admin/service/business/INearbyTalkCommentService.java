package com.ruoyi.mixun.admin.service.business;

import java.util.List;
import com.ruoyi.mixun.model.NearbyTalkComment;

/**
 * 说说评论Service接口
 *
 * @author ruoyi
 * @date 2023-07-29
 */
public interface INearbyTalkCommentService
{
    /**
     * 查询说说评论
     *
     * @param id 说说评论主键
     * @return 说说评论
     */
    public NearbyTalkComment selectNearbyTalkCommentById(Long id);

    /**
     * 查询说说评论列表
     *
     * @param nearbyTalkComment 说说评论
     * @return 说说评论集合
     */
    public List<NearbyTalkComment> selectNearbyTalkCommentList(NearbyTalkComment nearbyTalkComment);

    /**
     * 新增说说评论
     *
     * @param nearbyTalkComment 说说评论
     * @return 结果
     */
    public int insertNearbyTalkComment(NearbyTalkComment nearbyTalkComment);

    /**
     * 修改说说评论
     *
     * @param nearbyTalkComment 说说评论
     * @return 结果
     */
    public int updateNearbyTalkComment(NearbyTalkComment nearbyTalkComment);

    /**
     * 批量删除说说评论
     *
     * @param ids 需要删除的说说评论主键集合
     * @return 结果
     */
    public int deleteNearbyTalkCommentByIds(Long[] ids);

    /**
     * 删除说说评论信息
     *
     * @param id 说说评论主键
     * @return 结果
     */
    public int deleteNearbyTalkCommentById(Long id);
}
