package com.ruoyi.mixun.mapper;

import java.util.List;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.QaAnswerSheet;
import com.ruoyi.mixun.model.QaPaper;

/**
 * 用户答题卡Mapper接口
 *
 * @author ruoyi
 * @date 2023-04-03
 */
public interface QaAnswerSheetMapper extends BaseMapper<QaAnswerSheet>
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
     * 删除用户答题卡
     *
     * @param id 用户答题卡主键
     * @return 结果
     */
    public int deleteQaAnswerSheetById(Long id);

    /**
     * 批量删除用户答题卡
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteQaAnswerSheetByIds(Long[] ids);
}
