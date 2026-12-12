package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModel;
import lombok.*;

import java.util.Date;

/**
 * 题目答案对象 w_qa_answer
 *
 * @author ruoyi
 * @date 2023-04-03
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_qa_answer")
@ApiModel(value = "QaAnswer对象", description = "题目答案表")
public class QaAnswer extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * uid
     */
    @Excel(name = "uid")
    private Long uid;

    /**
     * 考卷id
     */
    @Excel(name = "考卷id")
    private Long paperId;

    /**
     * 题目id
     */
    @Excel(name = "题目id")
    private Long questonId;

    /**
     * 选项
     */
    @Excel(name = "选项")
    private Integer optionNo;

    /**
     * 选项内容
     */
    @Excel(name = "选项内容")
    private String optionContent;

    /**
     * 是否答案
     */
    @Excel(name = "是否答案")
    private Integer isAnswer;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

}
