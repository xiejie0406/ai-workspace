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
public class NearbyTalkListReply extends NearbyTalk {

    @ApiModelProperty("用户信息")
    private Userinfo userinfo;

    @ApiModelProperty("是否已点赞")
    private Boolean isLike;

    @ApiModelProperty("是否关注")
    private Boolean isFollow;

    @ApiModelProperty("top3")
    private String top3;

    private List<String> gifts;

    @ApiModelProperty("转发用户信息")
    private String forwardName;
    @ApiModelProperty("转发内容")
    private String forwardContent;
    @ApiModelProperty("转发图片")
    private String forwardImg;

//    @ApiModelProperty("是否分页")
//    private Boolean isPage;
}
