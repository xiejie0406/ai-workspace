package com.ruoyi.mixun.dto.business;

import com.ruoyi.mixun.model.Userinfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@ApiModel
@NoArgsConstructor
public class FrequentContactReply {

//    /** 昵称 */
//    @Excel(name = "自己平台用户昵称")
//    @ApiModelProperty(value = "自己平台用户昵称")
//    private String nickname;
//
//    /** 头像 */
//    @Excel(name = "自己平台用户头像")
//    @ApiModelProperty(value = "自己平台用户头像")
//    private String icon;

    @ApiModelProperty("用户信息或群信息")
    private Userinfo userinfo;

    @ApiModelProperty("作品数量")
    private Integer works;

    @ApiModelProperty("粉丝数量")
    private Integer Fans;

}
