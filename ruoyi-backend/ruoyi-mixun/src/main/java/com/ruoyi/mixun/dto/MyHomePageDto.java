package com.ruoyi.mixun.dto;

import com.ruoyi.mixun.model.Userinfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@ApiModel
@Data
@NoArgsConstructor
public class MyHomePageDto implements Serializable {

    private static final long serialVersionUID = 5210828385488194656L;

    @ApiModelProperty("用户信息")
    private Userinfo userinfo;

    @ApiModelProperty(value = "密询号")
    private String mixunId;
    @ApiModelProperty(value = "粉丝数")
    private Long fanCount;
    @ApiModelProperty(value = "关注数")
    private Long followCount;
    @ApiModelProperty(value = "点赞数")
    private Long likeCount;
    @ApiModelProperty(value = "作品数")
    private Long works;

    @ApiModelProperty("是否关注")
    private Boolean isAttention;

    @ApiModelProperty("是否好友")
    private Boolean isFriend;

}
