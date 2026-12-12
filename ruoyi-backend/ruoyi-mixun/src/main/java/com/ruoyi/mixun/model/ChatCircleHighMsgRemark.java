package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;

/**
 * 附近说说对象 w_nearby_talk
 *
 * @author ruoyi
 * @date 2023-07-29
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_chat_circle_high_msg_remark")
@ApiModel(value = "ChatCircleHighMsgRemark对象", description = "高赞消息")
public class ChatCircleHighMsgRemark extends BaseEntity {
    private static final long serialVersionUID = 14646L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "消息ID")
    private String msgId;

    /**
     * 点赞数
     */
    @Excel(name = "点赞数")
    private Integer likeNum;
    /**
     * 评论数
     */
    @Excel(name = "评论数")
    private Integer commentNum;

    @Excel(name = "分享数")
    private Integer shareNum;

//
//    /** 创建时间 */
//    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
//    private Date createTime;
//
//    /** 更新时间 */
//    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
//    private Date updateTime;
}
