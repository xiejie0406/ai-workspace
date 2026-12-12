package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModel;
import lombok.*;

import java.util.Date;

/**
 * 聊天黑名单用户列表 w_chat_user_blacklist
 *
 * @author ruoyi
 * @date 2023-09-10
 */

@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_chat_user_blacklist")
@ApiModel(value = "ChatUserBlacklist对象", description = "聊天黑名单用户列表")
public class ChatUserBlacklist extends BaseEntity {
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
    private Long uid;

    /**
     * 联系uid
     */
    @Excel(name = "联系uid")
    private Long relatedUid;

    /**
     * 备注
     */
    @Excel(name = "备注")
    private String remarkName;

    /**
     * 来源
     */
    @Excel(name = "来源")
    private String source;

    @Excel(name = "是否删除 1是0否")
    private Integer status;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @com.ruoyi.mixun.Excel(name = "创建时间", sort = Integer.MAX_VALUE, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;


}
