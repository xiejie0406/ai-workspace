package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class ChatGroupTagAddParam {

    /** group_id */
    @ApiModelProperty(value = "群聊id")
    private Long groupId;

    /** 标签 */
    @ApiModelProperty(value = "标签名称")
    private String label;
}
