package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class RealNameAuthParam implements Serializable {

    private static final long serialVersionUID = -6283863921292364891L;

    @NotBlank(message = "真实姓名不能为空")
    @ApiModelProperty(value = "真实姓名")
    private String realName;
    @NotBlank(message = "身份证号码不能为空")
    @ApiModelProperty(value = "身份证号码 AES加密然后base64，加密key为空串")
    private String idCardNo;
}
