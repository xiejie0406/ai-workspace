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
 * 群公告对象 w_chat_group_notice
 *
 * @author ruoyi
 * @date 2024-05-21
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_chat_group_notice")
public class ChatGroupNotice {
    private static final long serialVersionUID = 1L;

    /** 公告ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 群ID */
    @ApiModelProperty(value = "群ID")
    private Long groupId;

    /** 公告标题 */
    @ApiModelProperty(value = "公告标题")
    private String noticeTitle;


    /**
     * 说说图片
     */
    @Excel(name = "说说图片，多张图片逗号隔开")
    @ApiModelProperty(value = "公告图片，多张图片逗号隔开")
    private String img;

    /** 公告内容 */
    @ApiModelProperty(value = "公告内容")
    private String noticeContent;

    /** 公告状态（0正常 1关闭） */
    @ApiModelProperty(value = "公告状态（0正常 1关闭）")
    private Integer status;

    /** 创建者 */
    @ApiModelProperty(value = "创建者id")
    private Long createBy;

    /** 创建时间 */
    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /** 更新者 */
    @ApiModelProperty(value = "更新者id")
    private Long updateBy;

    /** 更新时间 */
    @ApiModelProperty(value = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

}