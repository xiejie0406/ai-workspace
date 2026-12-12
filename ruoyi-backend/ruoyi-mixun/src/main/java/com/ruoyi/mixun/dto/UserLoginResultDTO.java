package com.ruoyi.mixun.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class UserLoginResultDTO implements Serializable {
    private static final long serialVersionUID = 751531290837758538L;
    //    private Long uid;
    private String token;
    @ApiModelProperty(value = "是否新注册，1是0否")
    private int regFlag;
    private String wxNickname;
    private String wxAvatar;
}
