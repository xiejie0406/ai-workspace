package com.ruoyi.mixun.admin.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.admin.service.business.IQaAnswerService;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.QaAnswer;
import com.ruoyi.mixun.mapper.QaAnswerMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 题目答案Service业务层处理
 *
 * @author ruoyi
 * @date 2023-04-03
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.QaAnswerServiceImpl")
public class QaAnswerServiceImpl extends ServiceImpl<QaAnswerMapper, QaAnswer> implements IQaAnswerService {
    @Autowired
    private QaAnswerMapper qaAnswerMapper;

    /**
     * 查询题目答案
     *
     * @param id 题目答案主键
     * @return 题目答案
     */
    @Override
    public QaAnswer selectQaAnswerById(Long id) {
        return qaAnswerMapper.selectQaAnswerById(id);
    }

    /**
     * 查询题目答案列表
     *
     * @param qaAnswer 题目答案
     * @return 题目答案
     */
    @Override
    public List<QaAnswer> selectQaAnswerList(QaAnswer qaAnswer) {
        return qaAnswerMapper.selectQaAnswerList(qaAnswer);
    }

    /**
     * 新增题目答案
     *
     * @param qaAnswer 题目答案
     * @return 结果
     */
    @Override
    public int insertQaAnswer(QaAnswer qaAnswer) {
        qaAnswer.setCreateTime(DateUtils.getNowDate());
        return qaAnswerMapper.insertQaAnswer(qaAnswer);
    }

    /**
     * 修改题目答案
     *
     * @param qaAnswer 题目答案
     * @return 结果
     */
    @Override
    public int updateQaAnswer(QaAnswer qaAnswer) {
        return qaAnswerMapper.updateQaAnswer(qaAnswer);
    }

    /**
     * 批量删除题目答案
     *
     * @param ids 需要删除的题目答案主键
     * @return 结果
     */
    @Override
    public int deleteQaAnswerByIds(Long[] ids) {
        return qaAnswerMapper.deleteQaAnswerByIds(ids);
    }

    /**
     * 删除题目答案信息
     *
     * @param id 题目答案主键
     * @return 结果
     */
    @Override
    public int deleteQaAnswerById(Long id) {
        return qaAnswerMapper.deleteQaAnswerById(id);
    }
}
