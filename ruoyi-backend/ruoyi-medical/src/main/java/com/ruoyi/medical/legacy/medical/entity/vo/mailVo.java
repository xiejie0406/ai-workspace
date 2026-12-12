package com.ruoyi.medical.legacy.medical.entity.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
public class mailVo {

    @ApiModelProperty("路径")
    String url;

    @ApiModelProperty("收件邮箱")
    String mail;

    @ApiModelProperty("内容")
    String content;
}
