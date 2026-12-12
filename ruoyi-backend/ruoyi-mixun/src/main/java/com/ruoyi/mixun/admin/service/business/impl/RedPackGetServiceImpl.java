package com.ruoyi.mixun.admin.service.business.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.RedPackGet;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.mapper.RedPackGetMapper;
import com.ruoyi.mixun.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.mixun.admin.service.business.IRedPackGetService;

/**
 * 红包领取Service业务层处理
 *
 * @author ruoyi
 * @date 2023-03-06
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.RedPackGetServiceImpl")
public class RedPackGetServiceImpl extends ServiceImpl<RedPackGetMapper, RedPackGet> implements IRedPackGetService
{
    @Autowired
    private RedPackGetMapper redPackGetMapper;

    /**
     * 查询红包领取
     *
     * @param id 红包领取主键
     * @return 红包领取
     */
    @Override
    public RedPackGet selectRedPackGetById(Long id)
    {
        return redPackGetMapper.selectRedPackGetById(id);
    }

    /**
     * 查询红包领取列表
     *
     * @param redPackGet 红包领取
     * @return 红包领取
     */
    @Override
    public List<RedPackGet> selectRedPackGetList(RedPackGet redPackGet)
    {
        return redPackGetMapper.selectRedPackGetList(redPackGet);
    }

    /**
     * 新增红包领取
     *
     * @param redPackGet 红包领取
     * @return 结果
     */
    @Override
    public int insertRedPackGet(RedPackGet redPackGet)
    {
        return redPackGetMapper.insertRedPackGet(redPackGet);
    }


    @Override
    public boolean batchInsertRedPackGet(List<RedPackGet> redPackGetList)
    {
        redPackGetMapper.batchInsert(redPackGetList);
        return true;
    }


    /**
     * 修改红包领取
     *
     * @param redPackGet 红包领取
     * @return 结果
     */
    @Override
    public int updateRedPackGet(RedPackGet redPackGet)
    {
        return redPackGetMapper.updateRedPackGet(redPackGet);
    }

    /**
     * 批量删除红包领取
     *
     * @param ids 需要删除的红包领取主键
     * @return 结果
     */
    @Override
    public int deleteRedPackGetByIds(Long[] ids)
    {
        return redPackGetMapper.deleteRedPackGetByIds(ids);
    }

    /**
     * 删除红包领取信息
     *
     * @param id 红包领取主键
     * @return 结果
     */
    @Override
    public int deleteRedPackGetById(Long id)
    {
        return redPackGetMapper.deleteRedPackGetById(id);
    }

    //领取信息
    @Override
    public int insertinfo(HashMap<String, Object> bind) {
        return redPackGetMapper.insertinfo(bind);
    }

    //是否被领取过
    @Override
    public List<Map> selectok(String userid) {
        return redPackGetMapper.selectok(userid);
    }
}
