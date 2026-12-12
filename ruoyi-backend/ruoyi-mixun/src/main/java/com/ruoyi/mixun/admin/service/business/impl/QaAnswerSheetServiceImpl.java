package com.ruoyi.mixun.admin.service.business.impl;

import com.ruoyi.mixun.admin.service.business.IQaAnswerSheetService;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.QaAnswerSheet;
import com.ruoyi.mixun.mapper.QaAnswerSheetMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用户答题卡Service业务层处理
 *
 * @author ruoyi
 * @date 2023-04-03
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.QaAnswerSheetServiceImpl")
public class QaAnswerSheetServiceImpl implements IQaAnswerSheetService {
    @Autowired
    private QaAnswerSheetMapper qaAnswerSheetMapper;

    /**
     * 查询用户答题卡
     *
     * @param id 用户答题卡主键
     * @return 用户答题卡
     */
    @Override
    public QaAnswerSheet selectQaAnswerSheetById(Long id) {
        return qaAnswerSheetMapper.selectQaAnswerSheetById(id);
    }

    /**
     * 查询用户答题卡列表
     *
     * @param qaAnswerSheet 用户答题卡
     * @return 用户答题卡
     */
    @Override
    public List<QaAnswerSheet> selectQaAnswerSheetList(QaAnswerSheet qaAnswerSheet) {
        return qaAnswerSheetMapper.selectQaAnswerSheetList(qaAnswerSheet);
    }

    /**
     * 新增用户答题卡
     *
     * @param qaAnswerSheet 用户答题卡
     * @return 结果
     */
    @Override
    public int insertQaAnswerSheet(QaAnswerSheet qaAnswerSheet) {
        qaAnswerSheet.setCreateTime(DateUtils.getNowDate());
        return qaAnswerSheetMapper.insertQaAnswerSheet(qaAnswerSheet);
    }

    /**
     * 修改用户答题卡
     *
     * @param qaAnswerSheet 用户答题卡
     * @return 结果
     */
    @Override
    public int updateQaAnswerSheet(QaAnswerSheet qaAnswerSheet) {
        return qaAnswerSheetMapper.updateQaAnswerSheet(qaAnswerSheet);
    }

    /**
     * 批量删除用户答题卡
     *
     * @param ids 需要删除的用户答题卡主键
     * @return 结果
     */
    @Override
    public int deleteQaAnswerSheetByIds(Long[] ids) {
        return qaAnswerSheetMapper.deleteQaAnswerSheetByIds(ids);
    }

    /**
     * 删除用户答题卡信息
     *
     * @param id 用户答题卡主键
     * @return 结果
     */
    @Override
    public int deleteQaAnswerSheetById(Long id) {
        return qaAnswerSheetMapper.deleteQaAnswerSheetById(id);
    }
}
