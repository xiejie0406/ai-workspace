package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatGroupUpdateParam {

    @ApiModelProperty(value = "群聊ID")
    @NotNull(message = "ID不能为空")
    private Long id;

    @ApiModelProperty(value = "群聊名称")
    private String groupName;

    @ApiModelProperty(value = "群头像URL")
    private String icon;

//    @ApiModelProperty(value = "群聊状态")
//    private Integer status;

//    @ApiModelProperty(value = "群公告")
//    private String notice;

    @ApiModelProperty(value = "群介绍")
    private String groupIntroduction;

    @ApiModelProperty(value = "群标签")
    private String groupTag;



//    @ApiModelProperty(value = "群二维码URL")
//    private String qrCodeUrl;

//    /**
//     * 是否允许群成员邀请用户 0-允许 1-不允许, 默认0
//     */
//    @ApiModelProperty(value = "允许群成员邀请用户")
//    private Integer allowInvite;
}
