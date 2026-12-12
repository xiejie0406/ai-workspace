package com.ruoyi.mixun.chat.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@TableName("w_chat_group_user")
public class ChatGroupUser {
    private static final long serialVersionUID = 1L;


    @TableId(value = "id",type = IdType.AUTO)
    private Long id;


    private Long groupId;


    private Long uid;

    /**
     * 状态(0：正常，1：被禁言，2：被移出群聊,3:主动退群)
     */

    private Integer status;

    /**
     * 成员角色0-普通成员 1-管理员 2-群主 默认0
     */

    private Integer role;


    private String remark;


    private String nameInGroup;


    private Integer noDisturb;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

}
