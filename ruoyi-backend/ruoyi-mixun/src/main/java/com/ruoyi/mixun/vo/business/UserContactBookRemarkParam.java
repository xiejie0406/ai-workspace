package com.ruoyi.mixun.vo.business;

import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class UserContactBookRemarkParam extends PageParamRequest{

    @NotNull
    @ApiModelProperty(value = "对方的Uid")
    private Long id;

    /** 手机号 */
    @ApiModelProperty("手机号")
    private String phone;

    @ApiModelProperty("备注")
    private String remark;

    /** 备注名 */
    @ApiModelProperty("备注名")
    @Excel(name = "备注名")
    private String remarkName;
}
