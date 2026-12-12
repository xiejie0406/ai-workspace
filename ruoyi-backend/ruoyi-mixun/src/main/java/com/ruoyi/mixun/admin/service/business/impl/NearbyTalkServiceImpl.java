package com.ruoyi.mixun.admin.service.business.impl;

import java.util.List;

import com.ruoyi.mixun.admin.service.business.INearbyTalkService;
import com.ruoyi.mixun.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.mixun.mapper.NearbyTalkMapper;
import com.ruoyi.mixun.model.NearbyTalk;

/**
 * 附近说说Service业务层处理
 *
 * @author ruoyi
 * @date 2023-07-29
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.NearbyTalkServiceImpl")
public class NearbyTalkServiceImpl implements INearbyTalkService
{
    @Autowired
    private NearbyTalkMapper nearbyTalkMapper;

    /**
     * 查询附近说说
     *
     * @param id 附近说说主键
     * @return 附近说说
     */
    @Override
    public NearbyTalk selectNearbyTalkById(Long id)
    {
        return nearbyTalkMapper.selectNearbyTalkById(id);
    }

    /**
     * 查询附近说说列表
     *
     * @param nearbyTalk 附近说说
     * @return 附近说说
     */
    @Override
    public List<NearbyTalk> selectNearbyTalkList(NearbyTalk nearbyTalk)
    {
        return nearbyTalkMapper.selectNearbyTalkList(nearbyTalk);
    }

    /**
     * 新增附近说说
     *
     * @param nearbyTalk 附近说说
     * @return 结果
     */
    @Override
    public int insertNearbyTalk(NearbyTalk nearbyTalk)
    {
        nearbyTalk.setCreateTime(DateUtils.getNowDate());
        return nearbyTalkMapper.insertNearbyTalk(nearbyTalk);
    }

    /**
     * 修改附近说说
     *
     * @param nearbyTalk 附近说说
     * @return 结果
     */
    @Override
    public int updateNearbyTalk(NearbyTalk nearbyTalk)
    {
        nearbyTalk.setUpdateTime(DateUtils.getNowDate());
        return nearbyTalkMapper.updateNearbyTalk(nearbyTalk);
    }

    /**
     * 批量删除附近说说
     *
     * @param ids 需要删除的附近说说主键
     * @return 结果
     */
    @Override
    public int deleteNearbyTalkByIds(Long[] ids)
    {
        return nearbyTalkMapper.deleteNearbyTalkByIds(ids);
    }

    /**
     * 删除附近说说信息
     *
     * @param id 附近说说主键
     * @return 结果
     */
    @Override
    public int deleteNearbyTalkById(Long id)
    {
        return nearbyTalkMapper.deleteNearbyTalkById(id);
    }
}
