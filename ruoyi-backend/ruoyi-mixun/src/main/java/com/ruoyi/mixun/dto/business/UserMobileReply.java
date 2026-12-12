package com.ruoyi.mixun.dto.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@ApiModel
@Data
@NoArgsConstructor
@ToString
public class UserMobileReply implements Serializable {
    private static final long serialVersionUID = -6791332954862165431L;

    @ApiModelProperty("mobile")
    private String mobile;

}
