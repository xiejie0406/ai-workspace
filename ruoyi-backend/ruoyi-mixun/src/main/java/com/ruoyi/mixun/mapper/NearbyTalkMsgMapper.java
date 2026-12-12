package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.NearbyTalkMsg;

import java.util.List;

/**
 * 附近说说Mapper接口
 *
 * @author ruoyi
 * @date 2023-07-29
 */
public interface NearbyTalkMsgMapper extends BaseMapper<NearbyTalkMsg>
{
    /**
     * 查询附近说说
     *
     * @param id 附近说说主键
     * @return 附近说说
     */
    public NearbyTalkMsg selectNearbyTalkMsgById(Long id);

    /**
     * 查询附近说说列表
     *
     * @param nearbyTalk 附近说说
     * @return 附近说说集合
     */
    public List<NearbyTalkMsg> selectNearbyTalkMsgList(NearbyTalkMsg nearbyTalk);

    /**
     * 新增附近说说
     *
     * @param nearbyTalk 附近说说
     * @return 结果
     */
    public int insertNearbyTalkMsg(NearbyTalkMsg nearbyTalk);

    /**
     * 修改附近说说
     *
     * @param nearbyTalk 附近说说
     * @return 结果
     */
    public int updateNearbyTalkMsg(NearbyTalkMsg nearbyTalk);

    /**
     * 删除附近说说
     *
     * @param id 附近说说主键
     * @return 结果
     */
    public int deleteNearbyTalkMsgById(Long id);

    /**
     * 批量删除附近说说
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteNearbyTalkMsgByIds(Long[] ids);
}
