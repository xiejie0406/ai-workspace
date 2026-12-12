package com.ruoyi.mixun.admin.service.business;

import java.util.List;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.QaQuestion;

/**
 * 问答题目Service接口
 *
 * @author ruoyi
 * @date 2023-04-03
 */
public interface IQaQuestionService extends IService<QaQuestion>
{
    /**
     * 查询问答题目
     *
     * @param id 问答题目主键
     * @return 问答题目
     */
    public QaQuestion selectQaQuestionById(Long id);

    /**
     * 查询问答题目列表
     *
     * @param qaQuestion 问答题目
     * @return 问答题目集合
     */
    public List<QaQuestion> selectQaQuestionList(QaQuestion qaQuestion);

    /**
     * 新增问答题目
     *
     * @param qaQuestion 问答题目
     * @return 结果
     */
    public int insertQaQuestion(QaQuestion qaQuestion);

    /**
     * 修改问答题目
     *
     * @param qaQuestion 问答题目
     * @return 结果
     */
    public int updateQaQuestion(QaQuestion qaQuestion);

    /**
     * 批量删除问答题目
     *
     * @param ids 需要删除的问答题目主键集合
     * @return 结果
     */
    public int deleteQaQuestionByIds(Long[] ids);

    /**
     * 删除问答题目信息
     *
     * @param id 问答题目主键
     * @return 结果
     */
    public int deleteQaQuestionById(Long id);
}
