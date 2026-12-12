package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;

import java.util.Date;

@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_chat_group")
public class ChatGroup extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Excel(name = "ID")
    @TableId(value = "id",type = IdType.AUTO)
    private Long id;

    @Excel(name = "群聊名称")
    private String groupName;

    @Excel(name = "群主ID")
    private Long leaderId;

    @Excel(name = "群头像URL")
    private String icon;

    @Excel(name = "群聊状态")
    private Integer status;

    @ApiModelProperty(value = "群介绍")
    private String groupIntroduction;

    @ApiModelProperty(value = "群标签")
    private String groupTag;


    @Excel(name = "群公告")
    private String notice;

    @Excel(name = "群二维码URL")
    private String qrCodeUrl;
    @Excel(name = "群聊等级")
    private Integer grade;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @com.ruoyi.mixun.Excel(name = "创建时间", sort = Integer.MAX_VALUE, dateFormat = "yyyy-MM-dd HH:mm:ss" )
    private Date createTime;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    /**
     * 是否允许群成员邀请用户 0-允许 1-不允许 默认0
     */
    @Excel(name = "允许群成员邀请用户")
    @ApiModelProperty(value = "允许群成员邀请用户 0-允许 1-不允许")
    private Integer allowInvite;

}
