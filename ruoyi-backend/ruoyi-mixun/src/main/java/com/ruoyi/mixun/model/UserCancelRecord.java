package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.Excel;
import com.ruoyi.mixun.common.compatmodel.SuperEntityWithId;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * 用户注销记录对象 w_user_cancel_record
 *
 * @author ruoyi
 * @date 2021-08-05
 */
@Getter
@Setter
@ToString(callSuper = true)
@Accessors(chain = true)
@TableName(value = "w_user_cancel_record", autoResultMap = true)
public class UserCancelRecord extends SuperEntityWithId {

    private static final long serialVersionUID=1L;

    /** 用户ID */
    @Excel(name = "用户ID" )
    private Long uid;
    /** 审核状态 */
    @Excel(name = "审核状态" )
    private Integer auditStatus;
    /** 审核人 */
    private Long auditUid;
    /** 审核时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss" )
    @Excel(name = "审核时间" , width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss" )
    private Date auditTime;

    @Excel(name = "联系方式")
    @ApiModelProperty(value = "联系方式")
    private String phone;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Excel(name = "创建时间", sort = Integer.MAX_VALUE, dateFormat = "yyyy-MM-dd HH:mm:ss" )
    private Date createTime;

    /** 更新者 */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

}
