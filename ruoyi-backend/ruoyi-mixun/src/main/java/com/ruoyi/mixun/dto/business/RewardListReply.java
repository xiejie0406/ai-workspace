package com.ruoyi.mixun.dto.business;

import com.ruoyi.mixun.model.NearbyTalkReward;
import com.ruoyi.mixun.model.Userinfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@ApiModel
@NoArgsConstructor
public class RewardListReply extends NearbyTalkReward {

    @ApiModelProperty("用户信息")
    private Userinfo userinfo;

}
