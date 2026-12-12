package com.ruoyi.mixun.dto.business;

import com.ruoyi.mixun.model.NearbyTalkReward;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@ApiModel
@NoArgsConstructor
public class NearbyTalkRewardReply {

    @ApiModelProperty("未读数")
    private Integer unReadNumber;
    @ApiModelProperty("打赏集合")
    private List<NearbyTalkReward> nearbyTalkRewardList;

}
