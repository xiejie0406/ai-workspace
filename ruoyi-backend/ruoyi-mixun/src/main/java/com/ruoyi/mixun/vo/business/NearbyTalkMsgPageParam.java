package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@ApiModel
@Data
@NoArgsConstructor
public class NearbyTalkMsgPageParam extends PageParamRequest{

    @ApiModelProperty(value = "说说id集合")
    private List<Long> idList;

    @ApiModelProperty(value = "是否已读 1是0否")
    private Integer status;

    @ApiModelProperty(value = "消息类型 1点赞 2评论")
    private Integer msgType;

    @ApiModelProperty(value = "接收类型 1我收到的 2我发出的")
    private Integer receiveType;
}
