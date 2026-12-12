package com.ruoyi.mixun.admin.service.business;

import java.util.List;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.QaAnswer;

/**
 * 题目答案Service接口
 *
 * @author ruoyi
 * @date 2023-04-03
 */
public interface IQaAnswerService extends IService<QaAnswer>
{
    /**
     * 查询题目答案
     *
     * @param id 题目答案主键
     * @return 题目答案
     */
    public QaAnswer selectQaAnswerById(Long id);

    /**
     * 查询题目答案列表
     *
     * @param qaAnswer 题目答案
     * @return 题目答案集合
     */
    public List<QaAnswer> selectQaAnswerList(QaAnswer qaAnswer);

    /**
     * 新增题目答案
     *
     * @param qaAnswer 题目答案
     * @return 结果
     */
    public int insertQaAnswer(QaAnswer qaAnswer);

    /**
     * 修改题目答案
     *
     * @param qaAnswer 题目答案
     * @return 结果
     */
    public int updateQaAnswer(QaAnswer qaAnswer);

    /**
     * 批量删除题目答案
     *
     * @param ids 需要删除的题目答案主键集合
     * @return 结果
     */
    public int deleteQaAnswerByIds(Long[] ids);

    /**
     * 删除题目答案信息
     *
     * @param id 题目答案主键
     * @return 结果
     */
    public int deleteQaAnswerById(Long id);
}
