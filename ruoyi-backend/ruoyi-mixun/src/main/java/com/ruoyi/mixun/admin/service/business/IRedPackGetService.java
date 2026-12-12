package com.ruoyi.mixun.admin.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.RedPackGet;
import com.ruoyi.mixun.model.User;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 红包领取Service接口
 *
 * @author ruoyi
 * @date 2023-03-06
 */
public interface IRedPackGetService extends IService<RedPackGet>
{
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

    public boolean batchInsertRedPackGet(List<RedPackGet> redPackGetList);

    /**
     * 修改红包领取
     *
     * @param redPackGet 红包领取
     * @return 结果
     */
    public int updateRedPackGet(RedPackGet redPackGet);

    /**
     * 批量删除红包领取
     *
     * @param ids 需要删除的红包领取主键集合
     * @return 结果
     */
    public int deleteRedPackGetByIds(Long[] ids);

    /**
     * 删除红包领取信息
     *
     * @param id 红包领取主键
     * @return 结果
     */
    public int deleteRedPackGetById(Long id);

    int insertinfo(HashMap<String, Object> bind);

    List<Map> selectok(String userid);
}
