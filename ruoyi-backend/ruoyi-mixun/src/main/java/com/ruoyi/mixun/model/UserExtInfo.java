package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Date;

/**
 * 用户扩展资料信息（年龄、收入、学历、是否已婚、生日）
 */
@Data
@NoArgsConstructor
@TableName(value = "m_user_ext_info", autoResultMap = true)
public class UserExtInfo {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long uid;
    private String extInfo;
    private Date createTime;
    private Date updateTime;
}
