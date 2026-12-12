package com.ruoyi.mixun.admin.service.business.impl;

import com.ruoyi.mixun.admin.service.business.IQaPaperService;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.QaPaper;
import com.ruoyi.mixun.mapper.QaPaperMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 问答卷Service业务层处理
 *
 * @author ruoyi
 * @date 2023-04-03
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.QaPaperServiceImpl")
public class QaPaperServiceImpl implements IQaPaperService {
    @Autowired
    private QaPaperMapper qaPaperMapper;

    /**
     * 查询问答卷
     *
     * @param id 问答卷主键
     * @return 问答卷
     */
    @Override
    public QaPaper selectQaPaperById(Long id) {
        return qaPaperMapper.selectQaPaperById(id);
    }

    /**
     * 查询问答卷列表
     *
     * @param qaPaper 问答卷
     * @return 问答卷
     */
    @Override
    public List<QaPaper> selectQaPaperList(QaPaper qaPaper) {
        return qaPaperMapper.selectQaPaperList(qaPaper);
    }

    /**
     * 新增问答卷
     *
     * @param qaPaper 问答卷
     * @return 结果
     */
    @Override
    public int insertQaPaper(QaPaper qaPaper) {
        qaPaper.setCreateTime(DateUtils.getNowDate());
        return qaPaperMapper.insertQaPaper(qaPaper);
    }

    /**
     * 修改问答卷
     *
     * @param qaPaper 问答卷
     * @return 结果
     */
    @Override
    public int updateQaPaper(QaPaper qaPaper) {
        return qaPaperMapper.updateQaPaper(qaPaper);
    }

    /**
     * 批量删除问答卷
     *
     * @param ids 需要删除的问答卷主键
     * @return 结果
     */
    @Override
    public int deleteQaPaperByIds(Long[] ids) {
        return qaPaperMapper.deleteQaPaperByIds(ids);
    }

    /**
     * 删除问答卷信息
     *
     * @param id 问答卷主键
     * @return 结果
     */
    @Override
    public int deleteQaPaperById(Long id) {
        return qaPaperMapper.deleteQaPaperById(id);
    }
}
