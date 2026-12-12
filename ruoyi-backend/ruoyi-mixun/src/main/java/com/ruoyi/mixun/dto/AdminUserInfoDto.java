package com.ruoyi.mixun.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;


@ApiModel
@Data
@NoArgsConstructor
@ToString
public class AdminUserInfoDto {


    @ApiModelProperty(value = "自己平台用户昵称")
    private String nickname;

    /** 头像 */
    @ApiModelProperty(value = "自己平台用户头像")
    private String icon;

    @ApiModelProperty(value = "自己用户id")
    private Long uid;



}
