package com.ruoyi.mixun.vo.business;

import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class EmoteAddParam {

    /** 文件名称 */
    @Excel(name = "文件名称")
    @ApiModelProperty(value = "表情名称")
    private String name;


    /** 文件地址 */
    @Excel(name = "文件地址")
    @ApiModelProperty(value = "文件地址")
    private String url;
}
