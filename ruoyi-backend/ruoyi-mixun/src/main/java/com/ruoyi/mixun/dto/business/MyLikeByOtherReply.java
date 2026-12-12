package com.ruoyi.mixun.dto.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@ApiModel
@NoArgsConstructor
public class MyLikeByOtherReply {

    @ApiModelProperty("说说信息")
    private List<NearbyTalkListReply> nearbyTalkListReplies;

    @ApiModelProperty("是否分页")
    private Boolean isPage;
}
