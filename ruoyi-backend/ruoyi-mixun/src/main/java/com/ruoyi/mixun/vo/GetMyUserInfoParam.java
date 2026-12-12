package com.ruoyi.mixun.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class GetMyUserInfoParam implements Serializable {

    private static final long serialVersionUID = -2833725297562530790L;
    @ApiModelProperty("是否app激活")
    private Boolean activate;
}
