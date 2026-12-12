package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class ChatUserPageParam extends PageParamRequest {

//    @NotNull(message = "对方uid不能为空")
//    @ApiModelProperty(value = "对方uid")
//    private Long relatedUid;

}
