package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "ChatGroupUser对象",description = "群聊用户")
@TableName("w_chat_group_user")
public class ChatGroupUser {
    private static final long serialVersionUID = 1L;

    @Excel(name = "ID")
    @TableId(value = "id",type = IdType.AUTO)
    private Long id;

    @Excel(name = "群聊ID")
    private Long groupId;

    @Excel(name = "用户ID")
    private Long uid;

    /**
     * 状态(0：正常，1：被禁言，2：被移出群聊,3:主动退群)
     */
    @Excel(name = "群成员状态")
    private Integer status;

    /**
     * 成员角色0-普通成员 1-管理员 2-群主 默认0
     */
    @Excel(name = "群成员角色")
    private Integer role;

    @Excel(name = "群备注")
    private String remark;

    @Excel(name = "用户在群里的昵称")
    private String nameInGroup;

    @Excel(name = "免打扰 1开启 0关闭")
    @ApiModelProperty(value = "免打扰 1开启 0关闭")
    private Integer noDisturb;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

}
