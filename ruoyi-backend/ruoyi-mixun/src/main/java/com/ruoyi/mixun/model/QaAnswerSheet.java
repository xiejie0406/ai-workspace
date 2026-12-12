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
 * 用户答题卡对象 w_qa_answer_sheet
 *
 * @author ruoyi
 * @date 2023-04-03
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_qa_answer_sheet")
@ApiModel(value = "QaAnswerSheet对象", description = "用户答题卡")
public class QaAnswerSheet extends BaseEntity {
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

    @Excel(name = "targetUid")
    private Long targetUid;

    /**
     * 考卷id
     */
    @Excel(name = "考卷id")
    private Long paperId;

    /**
     * 准确率
     */
    @Excel(name = "准确率")
    private Integer precisionRate;

    @Excel(name = "状态 0未通过 1通过 2失效(对方已修改题目)")
    private Integer status;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

}
