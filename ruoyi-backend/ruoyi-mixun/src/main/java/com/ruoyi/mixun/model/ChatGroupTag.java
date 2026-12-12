package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;

/**
 * 标签对象 w_chat_group_tag
 *
 * @author ruoyi
 * @date 2024-05-21
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_chat_group_tag")
public class ChatGroupTag {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** group_id */
    @ApiModelProperty(value = "群聊id")
    private Long groupId;

    /** 标签 */
    @ApiModelProperty(value = "标签名称")
    private String label;
}
