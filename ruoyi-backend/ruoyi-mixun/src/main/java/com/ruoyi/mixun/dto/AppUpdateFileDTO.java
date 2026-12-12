package com.ruoyi.mixun.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * APP渠道包升级配置对象 m_app_update_file
 *
 * @author meiguang
 * @date 2021-08-04
 */
@Data
@NoArgsConstructor
@ToString
public class AppUpdateFileDTO {
    private Long id;
    @ApiModelProperty(value = "APP")
    private Integer appId;
    private String pkgName;
    @ApiModelProperty(value = "版本号")
    private Integer versionCode;
    @ApiModelProperty(value = "渠道")
    private String ch;
    @ApiModelProperty(value = "下载URL")
    private String downloadUrl;
    @ApiModelProperty(value = "是否可用")
    private Integer enabled;

}
