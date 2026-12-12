package com.ruoyi.mixun.dto.business;

import com.ruoyi.mixun.model.ChatGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@ApiModel
@NoArgsConstructor
public class ChatGroupReply extends ChatGroup {

    @ApiModelProperty(value = "免打扰 1开启 0关闭")
    private Integer noDisturb;

    @ApiModelProperty("是否置顶 1是0否")
    private Integer topCondition;
    private List<String> imgs;
}
