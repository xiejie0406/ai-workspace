package com.ruoyi.domain;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 题目答案对象 w_qa_answer
 *
 * @author ruoyi
 * @date 2023-04-03
 */
public class QaAnswer extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** id */
    private Long id;

    /** uid */
    @Excel(name = "uid")
    private Long uid;

    /** 考卷id */
    @Excel(name = "考卷id")
    private Long paperId;

    /** 题目id */
    @Excel(name = "题目id")
    private Long questonId;

    /** 选项 */
    @Excel(name = "选项")
    private Long optionNo;

    /** 选项内容 */
    @Excel(name = "选项内容")
    private String optionContent;

    /** 是否答案 */
    @Excel(name = "是否答案")
    private Integer isAnswer;

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getId()
    {
        return id;
    }
    public void setUid(Long uid)
    {
        this.uid = uid;
    }

    public Long getUid()
    {
        return uid;
    }
    public void setPaperId(Long paperId)
    {
        this.paperId = paperId;
    }

    public Long getPaperId()
    {
        return paperId;
    }
    public void setQuestonId(Long questonId)
    {
        this.questonId = questonId;
    }

    public Long getQuestonId()
    {
        return questonId;
    }
    public void setOptionNo(Long optionNo)
    {
        this.optionNo = optionNo;
    }

    public Long getOptionNo()
    {
        return optionNo;
    }
    public void setOptionContent(String optionContent)
    {
        this.optionContent = optionContent;
    }

    public String getOptionContent()
    {
        return optionContent;
    }
    public void setIsAnswer(Integer isAnswer)
    {
        this.isAnswer = isAnswer;
    }

    public Integer getIsAnswer()
    {
        return isAnswer;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("uid", getUid())
            .append("paperId", getPaperId())
            .append("questonId", getQuestonId())
            .append("optionNo", getOptionNo())
            .append("optionContent", getOptionContent())
            .append("isAnswer", getIsAnswer())
            .append("createTime", getCreateTime())
            .toString();
    }
}
