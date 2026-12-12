package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.mixun.dto.QaPaperListReply;
import com.ruoyi.mixun.dto.QaQuestionListReply;
import io.swagger.annotations.ApiModel;
import lombok.*;
import com.ruoyi.common.annotation.Excel;

import java.util.Date;

/**
 * 问答卷对象 w_qa_paper
 *
 * @author ruoyi
 * @date 2023-04-03
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_qa_paper")
@ApiModel(value="QaPaper对象", description="问答卷")
public class QaPaper extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** uid */
    @Excel(name = "uid")
    private Long uid;

    /** 考卷状态 */
    @Excel(name = "考卷状态")
    private Integer status;

    /** 通过达标率 */
    @Excel(name = "通过达标率")
    private Integer passRate;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    private String remark;

    @TableField(exist = false)
    private QaPaperListReply qaPaperListReply;
}
