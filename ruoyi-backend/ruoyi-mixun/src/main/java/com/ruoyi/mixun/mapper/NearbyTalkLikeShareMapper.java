package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.NearbyTalkLikeShare;
import com.ruoyi.mixun.dto.NearbyTalkLikeShareReply;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 点赞分享Mapper接口
 *
 * @author ruoyi
 * @date 2023-07-29
 */
public interface NearbyTalkLikeShareMapper extends BaseMapper<NearbyTalkLikeShare>
{
    /**
     * 查询点赞分享
     *
     * @param id 点赞分享主键
     * @return 点赞分享
     */
    public NearbyTalkLikeShare selectNearbyTalkLikeShareById(Long id);

    /**
     * 查询点赞分享列表
     *
     * @param nearbyTalkLikeShare 点赞分享
     * @return 点赞分享集合
     */
    public List<NearbyTalkLikeShare> selectNearbyTalkLikeShareList(NearbyTalkLikeShare nearbyTalkLikeShare);

    /**
     * 新增点赞分享
     *
     * @param nearbyTalkLikeShare 点赞分享
     * @return 结果
     */
    public int insertNearbyTalkLikeShare(NearbyTalkLikeShare nearbyTalkLikeShare);

    /**
     * 修改点赞分享
     *
     * @param nearbyTalkLikeShare 点赞分享
     * @return 结果
     */
    public int updateNearbyTalkLikeShare(NearbyTalkLikeShare nearbyTalkLikeShare);

    /**
     * 删除点赞分享
     *
     * @param id 点赞分享主键
     * @return 结果
     */
    public int deleteNearbyTalkLikeShareById(Long id);

    /**
     * 批量删除点赞分享
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteNearbyTalkLikeShareByIds(Long[] ids);

    List<NearbyTalkLikeShareReply> searchName(@Param("talkId") Long talkId, @Param("name") String name);
}
