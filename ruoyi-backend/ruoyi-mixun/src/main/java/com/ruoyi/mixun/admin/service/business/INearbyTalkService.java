package com.ruoyi.mixun.admin.service.business;

import java.util.List;
import com.ruoyi.mixun.model.NearbyTalk;

/**
 * 附近说说Service接口
 *
 * @author ruoyi
 * @date 2023-07-29
 */
public interface INearbyTalkService
{
    /**
     * 查询附近说说
     *
     * @param id 附近说说主键
     * @return 附近说说
     */
    public NearbyTalk selectNearbyTalkById(Long id);

    /**
     * 查询附近说说列表
     *
     * @param nearbyTalk 附近说说
     * @return 附近说说集合
     */
    public List<NearbyTalk> selectNearbyTalkList(NearbyTalk nearbyTalk);

    /**
     * 新增附近说说
     *
     * @param nearbyTalk 附近说说
     * @return 结果
     */
    public int insertNearbyTalk(NearbyTalk nearbyTalk);

    /**
     * 修改附近说说
     *
     * @param nearbyTalk 附近说说
     * @return 结果
     */
    public int updateNearbyTalk(NearbyTalk nearbyTalk);

    /**
     * 批量删除附近说说
     *
     * @param ids 需要删除的附近说说主键集合
     * @return 结果
     */
    public int deleteNearbyTalkByIds(Long[] ids);

    /**
     * 删除附近说说信息
     *
     * @param id 附近说说主键
     * @return 结果
     */
    public int deleteNearbyTalkById(Long id);
}
