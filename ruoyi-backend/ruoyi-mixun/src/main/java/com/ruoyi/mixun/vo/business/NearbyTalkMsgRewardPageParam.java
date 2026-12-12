package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class NearbyTalkMsgRewardPageParam extends PageParamRequest{


    @ApiModelProperty(value = "接收类型 1我收到的 2我发出的 3留言")
    private Integer receiveType;
}
