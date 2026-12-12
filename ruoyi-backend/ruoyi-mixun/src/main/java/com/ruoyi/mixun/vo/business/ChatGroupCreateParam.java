package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

@ApiModel
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatGroupCreateParam {

//    @NotBlank(message = "群聊列表不能为空")
    @NotEmpty
    @ApiModelProperty(value = "创建群聊用户ID列表")
    private List<Long> uidList;

}
