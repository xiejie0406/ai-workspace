package com.ruoyi.mixun.dto.business;

import com.ruoyi.mixun.model.NearbyTalk;
import com.ruoyi.mixun.model.Userinfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@ApiModel
@NoArgsConstructor
public class NearbyTalkDetailReply {

    @ApiModelProperty("说说信息")
    private NearbyTalk nearbyTalk;

    @ApiModelProperty("说说评论集合")
    private List<NearbyTalkCommentListReply> nearbyTalkComments;

    @ApiModelProperty("用户信息")
    private Userinfo userinfo;

    @ApiModelProperty("是否已点赞")
    private Boolean isLike;

    @ApiModelProperty("是否关注")
    private Boolean isFollow;

    @ApiModelProperty("top3")
    private String top3;

}
