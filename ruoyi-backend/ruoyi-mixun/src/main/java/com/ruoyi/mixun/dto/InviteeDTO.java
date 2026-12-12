package com.ruoyi.mixun.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

@ApiModel
@Data
@NoArgsConstructor
public class InviteeDTO implements Serializable {

    private static final long serialVersionUID = 5210828385488194655L;
    private Long uid;
    private String sex;
    private String nickname;
    private String avatarUrl;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date regTime;
    @ApiModelProperty(value = "账号状态 0正常1异常" )
    private Integer status;

}
