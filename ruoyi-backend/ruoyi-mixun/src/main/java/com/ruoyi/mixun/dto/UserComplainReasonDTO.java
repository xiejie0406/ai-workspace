package com.ruoyi.mixun.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class UserComplainReasonDTO implements Serializable {

    private static final long serialVersionUID = 7055285327714975849L;
    @ApiModelProperty(value = "ID" )
    private Long id;
    @ApiModelProperty(value = "举报原因" )
    private String reason;

}
