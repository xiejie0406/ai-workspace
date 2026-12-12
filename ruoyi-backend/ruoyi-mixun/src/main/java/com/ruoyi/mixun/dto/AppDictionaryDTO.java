package com.ruoyi.mixun.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.Date;

/**
 * 平台字典配置对象 m_app_dictionary
 *
 * @author ruoyi
 * @date 2021-08-03
 */
@Data
@NoArgsConstructor
@ToString
public class AppDictionaryDTO {
    private Long id;
    @ApiModelProperty(value = "分组")
    private String itemGroup;
    @ApiModelProperty(value = "key")
    private String itemKey;
    @ApiModelProperty(value = "value")
    private String itemValue;
    @ApiModelProperty(value = "描述")
    private String itemDesc;
    @ApiModelProperty(value = "类型：1-下发APP参数，2-后端参数")
    private Integer type;
    @ApiModelProperty(value = "创建时间")
    private Date createTime;
    @ApiModelProperty(value = "更新时间")
    private Date updateTime;
    @ApiModelProperty(value = "操作者")
    private String updateBy;

}
