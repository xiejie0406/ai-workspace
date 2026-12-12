package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class ChatUserDelParam {

//    @NotNull(message = "对方uid不能为空")
    @ApiModelProperty(value = "对方uid")
    private Long relatedUid;

    @ApiModelProperty(value = "群聊ID")
    private Long GroupId;

}
