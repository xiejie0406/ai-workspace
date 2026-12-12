package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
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
@TableName("w_chat_circle_like_share")
@ApiModel(value = "ChatCircleLikeShare对象", description = "高赞消息点赞分享对象")
public class ChatCircleLikeShare extends BaseEntity {
    private static final long serialVersionUID = 1123332L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 说说ID
     */
    @ApiModelProperty(value = "圈子ID")
    private Long circleId;

    @ApiModelProperty(value = "消息ID")
    private String msgId;

    @ApiModelProperty(value = "评论ID")
    private Long commentId;

    @ApiModelProperty(value = "操作类型 类型 1点赞 2分享")
    private Integer type;

    /**
     * uid
     */
    @ApiModelProperty(value = "uid")
    private Long uid;


    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
