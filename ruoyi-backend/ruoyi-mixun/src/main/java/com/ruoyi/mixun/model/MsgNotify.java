package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;

import java.util.Date;

/**
 * 消息通知对象 w_msg_notify
 *
 * @author ruoyi
 * @date 2023-03-24
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_msg_notify")
@ApiModel(value="MsgNotify对象", description="消息通知表")
public class MsgNotify extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** id */
    @Excel(name = "id")
    private Long id;

    /** uid */
    @Excel(name = "uid")
    private Long uid;

    /** 标题 */
    @ApiModelProperty(value = "标题")
    @Excel(name = "标题")
    private String title;

    /** 通知类型 */
    @Excel(name = "通知类型")
    @ApiModelProperty(value = "通知类型 1系统消息 2被举报  3账号冻结 4账号恢复")
    private Integer notifyType;

    /** 消息类型 */
    @Excel(name = "消息类型")
    @ApiModelProperty(value = "消息类型 1文本消息 2图片消息 3外部跳转")
    private Integer msgType;

    /** 消息封面 */
    @Excel(name = "消息封面")
    @ApiModelProperty(value = "消息封面")
    private String msgCover;

    /** 跳转url */
    @Excel(name = "跳转url")
    @ApiModelProperty(value = "跳转url")
    private String jumpUrl;

    /** 消息内容 */
    @Excel(name = "消息内容")
    @ApiModelProperty(value = "消息内容")
    private String content;

    /** 是否已读 */
    @Excel(name = "是否已读")
    @ApiModelProperty(value = "是否已读 1是0否")
    private Integer isRead;

    /** 创建者 */
    private String createBy;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

}
