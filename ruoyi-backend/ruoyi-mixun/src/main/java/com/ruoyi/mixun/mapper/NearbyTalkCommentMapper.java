package com.ruoyi.mixun.mapper;

import java.util.List;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.NearbyTalk;
import com.ruoyi.mixun.model.NearbyTalkComment;

/**
 * 说说评论Mapper接口
 *
 * @author ruoyi
 * @date 2023-07-29
 */
public interface NearbyTalkCommentMapper extends BaseMapper<NearbyTalkComment>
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
     * 删除说说评论
     *
     * @param id 说说评论主键
     * @return 结果
     */
    public int deleteNearbyTalkCommentById(Long id);

    /**
     * 批量删除说说评论
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteNearbyTalkCommentByIds(Long[] ids);
}
