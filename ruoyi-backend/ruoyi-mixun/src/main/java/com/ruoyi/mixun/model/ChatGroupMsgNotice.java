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
@TableName("w_chat_group_msg_notice")
public class ChatGroupMsgNotice {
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

    @ApiModelProperty("群成员名字")
    private String relatedName;

    @ApiModelProperty("类型")
    private Integer noticeType;

    @ApiModelProperty("1 同意 2拒绝")
    private Integer addState;

    @ApiModelProperty(value = "群uid")
    private Long groupId;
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
