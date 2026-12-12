package com.ruoyi.mixun.dto.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@ApiModel
@Data
@NoArgsConstructor
public class UserAlipayBindingDTO implements Serializable {
    private static final long serialVersionUID = -8739809189772792694L;

    @ApiModelProperty("支付宝账号")
    private String alipayAccount;

    @ApiModelProperty("真实姓名")
    private String realName;
}
