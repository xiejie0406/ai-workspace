package com.ruoyi.mixun.dto.business;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
@ToString
public class UserComplainDTO implements Serializable {
    @ApiModelProperty("举报人uid")
    private Long uid;//举报人uid
    @ApiModelProperty("被举报人uid")
    private Long reportedUid; //被举报人uid
    @ApiModelProperty("举报原因")
    private String reason;//举报原因

    @ApiModelProperty("举报详情")
    private String detail;
    @ApiModelProperty("举报时间")
    private Date reportTime;
}
