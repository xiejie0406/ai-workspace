package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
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
@TableName("w_chat_user_list")
@ApiModel(value = "ChatUserList对象", description = "聊天圈子")
public class ChatUserList extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** uid */
    @ApiModelProperty("用户id")
    @Excel(name = "uid")
    private Long uid;

    /** 联系uid */
    @ApiModelProperty("联系的用户id")
    @Excel(name = "联系uid")
    private Long relatedUid;

    @ApiModelProperty("群聊id")
    private Long groupId;

    /** 备注名 */
    @ApiModelProperty("备注名")
    @Excel(name = "备注名")
    private String remarkName;

    /** 来源 */
    @ApiModelProperty("来源")
    @Excel(name = "来源")
    private String source;

    @ApiModelProperty("是否删除 1是0否")
    @Excel(name = "是否删除 1是0否")
    private Integer status;

    @ApiModelProperty("是否置顶 1是0否")
    private Integer topCondition;

    /** 创建时间 */
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @com.ruoyi.mixun.Excel(name = "创建时间", sort = Integer.MAX_VALUE, dateFormat = "yyyy-MM-dd HH:mm:ss" )
    private Date createTime;

    /** 更新时间 */
    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;




}
