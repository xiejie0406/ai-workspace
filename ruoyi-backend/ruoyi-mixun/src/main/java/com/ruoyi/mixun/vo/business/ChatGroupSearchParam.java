package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatGroupSearchParam {

    @ApiModelProperty(value = "群聊ID")
    private Long id;

    @ApiModelProperty(value = "昵称")
    private String nickname;

    public ChatGroupSearchParam(Long id) {
        this.id = id;
    }
}
