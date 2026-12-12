package com.ruoyi.mixun.chat.domain;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.util.Date;

/**
 * 聊天用户列表对象 w_chat_user_list
 *
 * @author ruoyi
 * @date 2023-09-10
 */

@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "w_chat_user_list", autoResultMap = true)
public class ChatUserList
{
    private static final long serialVersionUID = 1L;

    /** ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** uid */
    private Long uid;

    private Long groupId;

    /** 联系uid */
    private Long relatedUid;

    /** 备注名 */
    private String remarkName;

    /** 来源 */
    private String source;
    private Integer status;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
}
