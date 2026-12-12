package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;

import java.util.Date;

/**
 * 表情包对象 w_file
 *
 * @author ruoyi
 * @date 2024-05-21
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_nearby_talk_msg_reward")
public class NearbyTalkMsgReward {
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

    /**
     * 关联uid
     */
    @Excel(name = "关联uid")
    @ApiModelProperty(value = "关联uid")
    private Long relatedUid;

    /**
     * 说说id
     */
    @Excel(name = "说说id")
    @ApiModelProperty(value = "说说id")
    private Long talkId;


    @ApiModelProperty("数量")
    private Integer amount;

    @ApiModelProperty("金额")
    private Integer money;

    @ApiModelProperty("内容")
    private String content;

    /** 头像 */
    @ApiModelProperty(value = "自己平台用户头像")
    private String icon;



    @ApiModelProperty("打赏人名字")
    private String payName;

    @Excel(name = "未读消息数")
    @ApiModelProperty(value = "未读消息数")
    private Integer unreadNum;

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
