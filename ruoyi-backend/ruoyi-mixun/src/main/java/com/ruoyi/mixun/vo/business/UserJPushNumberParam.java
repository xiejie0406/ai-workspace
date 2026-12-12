package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@ToString
@ApiModel
@NoArgsConstructor
public class UserJPushNumberParam implements Serializable {

    private static final long serialVersionUID = -6638061688111713256L;

    @ApiModelProperty("注册id")
    private String id;
}
