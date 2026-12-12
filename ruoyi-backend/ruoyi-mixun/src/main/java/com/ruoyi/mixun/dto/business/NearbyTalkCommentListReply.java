package com.ruoyi.mixun.dto.business;

import com.ruoyi.mixun.model.NearbyTalkComment;
import com.ruoyi.mixun.model.Userinfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@ApiModel
@NoArgsConstructor
public class NearbyTalkCommentListReply extends NearbyTalkComment {

    @ApiModelProperty("用户信息")
    private Userinfo userinfo;

    @ApiModelProperty("是否已点赞")
    private Boolean isLike;

}
