package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

@Data
@ToString
@ApiModel
@NoArgsConstructor
public class UserInfoRequest implements Serializable {

    private static final long serialVersionUID = -6638061688111713253L;


    @NotNull(message = "uid为空")
    @ApiModelProperty("uid")
    private Long uid;
}
