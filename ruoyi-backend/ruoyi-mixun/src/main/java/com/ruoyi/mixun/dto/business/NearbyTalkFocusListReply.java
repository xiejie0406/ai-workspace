package com.ruoyi.mixun.dto.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@ApiModel
@NoArgsConstructor
public class NearbyTalkFocusListReply {

    @ApiModelProperty("说说信息")
    private List<NearbyTalkListReply> nearbyTalkListReplies;

    @ApiModelProperty("查询结果的偏移量")
    private Integer os;

    @ApiModelProperty("上一次查询的最小时间戳")
    private Long minTime;
}
