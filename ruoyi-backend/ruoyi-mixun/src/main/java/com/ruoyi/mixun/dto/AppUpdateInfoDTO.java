package com.ruoyi.mixun.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.Date;

@Data
@NoArgsConstructor
@ToString
public class AppUpdateInfoDTO {
    private static final long serialVersionUID = -5146977621431611058L;
    private Boolean needUpdate;
    private String versionName;
    private Integer versionCode;
    private Integer isForced;
    private Date releaseTime;
    private String releaseDesc;
    private String downloadUrl;
}
