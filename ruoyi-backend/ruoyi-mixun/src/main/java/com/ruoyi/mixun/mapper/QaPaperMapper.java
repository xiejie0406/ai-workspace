package com.ruoyi.mixun.mapper;

import java.util.List;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.QaPaper;
import com.ruoyi.mixun.model.RedPackGet;

/**
 * 问答卷Mapper接口
 *
 * @author ruoyi
 * @date 2023-04-03
 */
public interface QaPaperMapper extends BaseMapper<QaPaper>
{
    /**
     * 查询问答卷
     *
     * @param id 问答卷主键
     * @return 问答卷
     */
    public QaPaper selectQaPaperById(Long id);

    /**
     * 查询问答卷列表
     *
     * @param qaPaper 问答卷
     * @return 问答卷集合
     */
    public List<QaPaper> selectQaPaperList(QaPaper qaPaper);

    /**
     * 新增问答卷
     *
     * @param qaPaper 问答卷
     * @return 结果
     */
    public int insertQaPaper(QaPaper qaPaper);

    /**
     * 修改问答卷
     *
     * @param qaPaper 问答卷
     * @return 结果
     */
    public int updateQaPaper(QaPaper qaPaper);

    /**
     * 删除问答卷
     *
     * @param id 问答卷主键
     * @return 结果
     */
    public int deleteQaPaperById(Long id);

    /**
     * 批量删除问答卷
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteQaPaperByIds(Long[] ids);
}
