package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class ChatUserRemarkNameSaveParam {


    @NotNull(message = "联系uid不能为空")
    @ApiModelProperty(value = "联系uid")
    private Long relatedUid;

    @ApiModelProperty(value = "备注名")
    private String remarkName;


}
