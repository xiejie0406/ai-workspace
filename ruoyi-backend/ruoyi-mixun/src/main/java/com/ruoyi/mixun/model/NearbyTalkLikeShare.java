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
 * 点赞分享对象 w_nearby_talk_like_share
 *
 * @author ruoyi
 * @date 2023-07-29
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_nearby_talk_like_share")
@ApiModel(value = "NearbyTalkLikeShare对象", description = "点赞分享对象")
public class NearbyTalkLikeShare extends BaseEntity {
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

    @Excel(name = "评论ID")
    private Long commentId;

    /**
     * 操作类型
     */
    @Excel(name = "操作类型 类型 1点赞 2分享")
    private Integer type;

    /**
     * uid
     */
    @Excel(name = "uid")
    private Long uid;


    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
