package com.ruoyi.mixun.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.Date;

/**
 * APP包升级配置对象 m_app_update
 *
 * @author meiguang
 * @date 2021-08-03
 */
@Data
@NoArgsConstructor
@ToString
public class AppUpdateDTO {

    private Long id;



    @ApiModelProperty(value = "APP ID")
    private Long appId;


    private String pkgName;

    @ApiModelProperty(value = "版本名称")
    private String versionName;



    @ApiModelProperty(value = "版本号")
    private Integer versionCode;



    @ApiModelProperty(value = "是否强制更新：0-否，1-是")
    private Integer isForced;



    @ApiModelProperty(value = "版本发布时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date releaseTime;



    @ApiModelProperty(value = "版本升级内容")
    private String releaseDesc;



    @ApiModelProperty(value = "下载url")
    private String downloadUrl;



    private Date createTime;



}
