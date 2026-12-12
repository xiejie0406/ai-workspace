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
 * 问答题目对象 w_qa_question
 *
 * @author ruoyi
 * @date 2023-04-03
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_qa_question")
@ApiModel(value = "QaQuestion对象", description = "问答题目表")
public class QaQuestion extends BaseEntity {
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
     * 题目标题
     */
    @Excel(name = "题目标题")
    private String title;

    /**
     * 题目类型
     */
    @Excel(name = "题目类型")
    private Integer questionType;

    /**
     * 题目图片
     */
    @Excel(name = "题目图片")
    private String questionImg;

    /**
     * 排序(升序)
     */
    @Excel(name = "排序(升序) ")
    private Integer sort;

    /**
     * 状态
     */
    @Excel(name = "状态")
    private Integer status;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    private String remark;


}
