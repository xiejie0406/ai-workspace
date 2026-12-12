package com.ruoyi.mixun.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class SendSmsParam implements Serializable {
    private static final long serialVersionUID = 973482069904725105L;
    @ApiModelProperty("短信类型 1登录 2发布信息 3提现绑定")
    private Integer type;
    private String mobile;
}
