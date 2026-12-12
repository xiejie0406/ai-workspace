package com.ruoyi.mixun.vo.business;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@ApiModel
@Data
@NoArgsConstructor
public class privateDateParam extends PageParamRequest {

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "消息时间")
    private Date msgTime;

    @ApiModelProperty(value = "发送者id")
    private Long fromId;

}
