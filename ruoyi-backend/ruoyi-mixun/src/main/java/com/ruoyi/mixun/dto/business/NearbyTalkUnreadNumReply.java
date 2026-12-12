package com.ruoyi.mixun.dto.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@ApiModel
@NoArgsConstructor
public class NearbyTalkUnreadNumReply {

    @ApiModelProperty("未读消息数")
    private Long unreadNum;

    @ApiModelProperty("未读说说消息id集合")
    private List<Long> nearbyIdList;


}
