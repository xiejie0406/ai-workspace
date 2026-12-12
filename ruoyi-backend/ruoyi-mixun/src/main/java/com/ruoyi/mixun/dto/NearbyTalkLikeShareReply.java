package com.ruoyi.mixun.dto;

import com.ruoyi.mixun.model.NearbyTalkLikeShare;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@ApiModel
@NoArgsConstructor
public class NearbyTalkLikeShareReply extends NearbyTalkLikeShare {

    @ApiModelProperty("用户信息")
    private AdminUserInfoDto userinfo;

}
