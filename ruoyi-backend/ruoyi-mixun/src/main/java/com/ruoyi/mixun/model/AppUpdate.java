package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.mixun.Excel;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.Date;

@Data
@NoArgsConstructor
@ToString
@TableName(value = "w_app_update", autoResultMap = true)
public class AppUpdate extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    @Excel(name = "APP ID")
    private Long appId;
    @Excel(name = "版本名称")
    private String versionName;
    @Excel(name = "版本号")
    private Integer versionCode;
    @Excel(name = "是否强制更新")
    private Integer isForced;
    @Excel(name = "版本发布时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date  releaseTime;
    @Excel(name = "版本升级内容")
    private String releaseDesc;
    @Excel(name = "下载url")
    private String downloadUrl;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
