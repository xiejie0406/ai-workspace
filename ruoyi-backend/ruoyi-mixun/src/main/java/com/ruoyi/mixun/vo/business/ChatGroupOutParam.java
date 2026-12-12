package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import java.util.List;

@ApiModel
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatGroupOutParam {
    @ApiModelProperty(value = "群聊ID")
    @NotNull
    private Long groupId;

    @ApiModelProperty(value = "被踢用户ID列表")
    private List<Long> uidList;
}
