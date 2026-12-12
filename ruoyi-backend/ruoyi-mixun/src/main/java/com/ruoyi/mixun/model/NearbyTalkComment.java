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
 * 说说评论对象 w_nearby_talk_comment
 *
 * @author ruoyi
 * @date 2023-07-29
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_nearby_talk_comment")
@ApiModel(value = "NearbyTalkComment对象", description = "说说评论对象")
public class NearbyTalkComment extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 说说ID
     */
    @Excel(name = "说说ID")
    private Long talkId;

    /**
     * 引用评论ID，评论说说为0
     */
    @Excel(name = "引用评论ID，评论说说为0")
    private Long commentId;

    /**
     * 评论内容
     */
    @Excel(name = "评论内容")
    private String commentContent;

    /**
     * 评论uid
     */
    @Excel(name = "评论uid")
    private Long uid;

    /**
     * 操作类型
     */
    @Excel(name = "操作类型 类型 1点赞 2评论")
    private Integer type;


    @Excel(name = "点赞数")
    private Long likeNum;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

}
