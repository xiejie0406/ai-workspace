package com.ruoyi.mixun.dto.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;


@ApiModel
@Data
@NoArgsConstructor
@ToString
public class RedPackGetReply {
    @ApiModelProperty(value = "红包地址")
    private String redPackUrl;

}
