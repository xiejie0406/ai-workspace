package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@TableName(value = "m_app_update", autoResultMap = true)
public class AppUpdateInfo {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long appId;
    private String versionName;
    private Integer versionCode;
    private Boolean forced;
    private String releaseTime;
    private String releaseDesc;
    private String downloadUrl;
}
