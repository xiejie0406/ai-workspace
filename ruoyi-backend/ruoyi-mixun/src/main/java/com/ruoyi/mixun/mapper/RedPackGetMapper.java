package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.RedPackGet;
import org.apache.ibatis.annotations.Mapper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 红包领取Mapper接口
 *
 * @author ruoyi
 * @date 2023-03-06
 */
@Mapper
public interface RedPackGetMapper extends BaseMapper<RedPackGet> {
    /**
     * 查询红包领取
     *
     * @param id 红包领取主键
     * @return 红包领取
     */
    public RedPackGet selectRedPackGetById(Long id);

    /**
     * 查询红包领取列表
     *
     * @param redPackGet 红包领取
     * @return 红包领取集合
     */
    public List<RedPackGet> selectRedPackGetList(RedPackGet redPackGet);

    /**
     * 新增红包领取
     *
     * @param redPackGet 红包领取
     * @return 结果
     */
    public int insertRedPackGet(RedPackGet redPackGet);

    void batchInsert(List<RedPackGet> list);

    /**
     * 修改红包领取
     *
     * @param redPackGet 红包领取
     * @return 结果
     */
    public int updateRedPackGet(RedPackGet redPackGet);

    /**
     * 删除红包领取
     *
     * @param id 红包领取主键
     * @return 结果
     */
    public int deleteRedPackGetById(Long id);

    /**
     * 批量删除红包领取
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteRedPackGetByIds(Long[] ids);

    int insertinfo(HashMap<String, Object> bind);

    List<Map> selectok(String userid);
}
