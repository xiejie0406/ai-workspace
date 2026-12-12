package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class privateGroupDateParam extends PageParamRequest {

//    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
//    @ApiModelProperty(value = "消息时间")
//    private Date msgTime;

    @ApiModelProperty(value = "最大id")
    private Long id;

    @ApiModelProperty(value = "发送者id")
    private Long groupId;

}
