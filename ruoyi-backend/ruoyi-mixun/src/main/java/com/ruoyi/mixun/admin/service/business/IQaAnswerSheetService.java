package com.ruoyi.mixun.admin.service.business;

import java.util.List;
import com.ruoyi.mixun.model.QaAnswerSheet;

/**
 * 用户答题卡Service接口
 *
 * @author ruoyi
 * @date 2023-04-03
 */
public interface IQaAnswerSheetService
{
    /**
     * 查询用户答题卡
     *
     * @param id 用户答题卡主键
     * @return 用户答题卡
     */
    public QaAnswerSheet selectQaAnswerSheetById(Long id);

    /**
     * 查询用户答题卡列表
     *
     * @param qaAnswerSheet 用户答题卡
     * @return 用户答题卡集合
     */
    public List<QaAnswerSheet> selectQaAnswerSheetList(QaAnswerSheet qaAnswerSheet);

    /**
     * 新增用户答题卡
     *
     * @param qaAnswerSheet 用户答题卡
     * @return 结果
     */
    public int insertQaAnswerSheet(QaAnswerSheet qaAnswerSheet);

    /**
     * 修改用户答题卡
     *
     * @param qaAnswerSheet 用户答题卡
     * @return 结果
     */
    public int updateQaAnswerSheet(QaAnswerSheet qaAnswerSheet);

    /**
     * 批量删除用户答题卡
     *
     * @param ids 需要删除的用户答题卡主键集合
     * @return 结果
     */
    public int deleteQaAnswerSheetByIds(Long[] ids);

    /**
     * 删除用户答题卡信息
     *
     * @param id 用户答题卡主键
     * @return 结果
     */
    public int deleteQaAnswerSheetById(Long id);
}
