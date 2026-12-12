package com.ruoyi.mixun.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class UserPasswordLoginParam implements Serializable {

    private static final long serialVersionUID = -797373497400755175L;
    @ApiModelProperty(value = "密询号")
    private String mixunId;
    @ApiModelProperty(value = "密码")
    private String password;
    @ApiModelProperty(value = "邀请人id")
    private Long inviterUid;


}
