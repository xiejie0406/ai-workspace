package com.ruoyi.mixun.dto.business;

import com.ruoyi.mixun.model.NearbyTalkMsg;
import com.ruoyi.mixun.model.Userinfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@ApiModel
@NoArgsConstructor
public class NearbyTalkMsgListReply extends NearbyTalkMsg {

    @ApiModelProperty("用户信息")
    private Userinfo userinfo;

    @ApiModelProperty("评论内容")
    private String commentContent;

    @ApiModelProperty("说说内容")
    private String talkContent;

    @ApiModelProperty("说说图片，多张图片逗号隔开")
    private String img;

}
