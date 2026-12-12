package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class AliFaceParam {

    @ApiModelProperty("真实姓名")
    public String certificateName;
    @ApiModelProperty("身份证")
    public String certificateNumber;

    public String metaInfo;

}
