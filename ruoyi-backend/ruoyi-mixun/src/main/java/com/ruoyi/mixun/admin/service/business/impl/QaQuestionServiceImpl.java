package com.ruoyi.mixun.admin.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.admin.service.business.IQaQuestionService;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.QaQuestion;
import com.ruoyi.mixun.mapper.QaQuestionMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 问答题目Service业务层处理
 *
 * @author ruoyi
 * @date 2023-04-03
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.QaQuestionServiceImpl")
public class QaQuestionServiceImpl extends ServiceImpl<QaQuestionMapper, QaQuestion> implements IQaQuestionService {
    @Autowired
    private QaQuestionMapper qaQuestionMapper;

    /**
     * 查询问答题目
     *
     * @param id 问答题目主键
     * @return 问答题目
     */
    @Override
    public QaQuestion selectQaQuestionById(Long id) {
        return qaQuestionMapper.selectQaQuestionById(id);
    }

    /**
     * 查询问答题目列表
     *
     * @param qaQuestion 问答题目
     * @return 问答题目
     */
    @Override
    public List<QaQuestion> selectQaQuestionList(QaQuestion qaQuestion) {
        return qaQuestionMapper.selectQaQuestionList(qaQuestion);
    }

    /**
     * 新增问答题目
     *
     * @param qaQuestion 问答题目
     * @return 结果
     */
    @Override
    public int insertQaQuestion(QaQuestion qaQuestion) {
        qaQuestion.setCreateTime(DateUtils.getNowDate());
        return qaQuestionMapper.insertQaQuestion(qaQuestion);
    }

    /**
     * 修改问答题目
     *
     * @param qaQuestion 问答题目
     * @return 结果
     */
    @Override
    public int updateQaQuestion(QaQuestion qaQuestion) {
        qaQuestion.setUpdateTime(DateUtils.getNowDate());
        return qaQuestionMapper.updateQaQuestion(qaQuestion);
    }

    /**
     * 批量删除问答题目
     *
     * @param ids 需要删除的问答题目主键
     * @return 结果
     */
    @Override
    public int deleteQaQuestionByIds(Long[] ids) {
        return qaQuestionMapper.deleteQaQuestionByIds(ids);
    }

    /**
     * 删除问答题目信息
     *
     * @param id 问答题目主键
     * @return 结果
     */
    @Override
    public int deleteQaQuestionById(Long id) {
        return qaQuestionMapper.deleteQaQuestionById(id);
    }
}
