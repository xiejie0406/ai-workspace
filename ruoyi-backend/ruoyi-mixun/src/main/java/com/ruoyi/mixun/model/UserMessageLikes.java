package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;

import java.util.Date;


@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_user_message_likes")
@ApiModel(value = "UserMessageLikes对象", description = "消息点赞表")
public class UserMessageLikes extends BaseEntity {
    private static final long serialVersionUID = 1L;
    /**
     * ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    /**
     * uid
     */
    @Excel(name = "uid")
    @ApiModelProperty(value = "用户id")
    private Long uid;

    @Excel(name = "关联uid")
    @ApiModelProperty(value = "关联uid")
    private Long relatedUid;

    @Excel(name = "说说id")
    @ApiModelProperty(value = "说说id")
    private String messageId;

    @ApiModelProperty(value = "群聊id")
    private Long groupId;

    @ApiModelProperty(value = "圈子id")
    private Long circleId;


    @Excel(name = "消息类型")
    @ApiModelProperty(value = "消息类型")
    private Integer msgType;
    

    /**
     * 是否已读 1是0否
     */
    @Excel(name = "是否已读 1是0否")
    @ApiModelProperty(value = "是否已读 1是0否")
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
}
