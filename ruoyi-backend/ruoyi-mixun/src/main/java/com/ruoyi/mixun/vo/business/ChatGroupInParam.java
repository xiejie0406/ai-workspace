package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@ApiModel
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatGroupInParam {
    @ApiModelProperty(value = "群聊ID")
    @NotNull(message = "群聊ID不能为空")
    private Long GroupId;
//    @ApiModelProperty(value = "进群方式 1-扫码")
//    private Integer way;
    @ApiModelProperty(value = "被邀请用户ID列表")
//    @NotBlank
    @NotEmpty
    private List<Long> uidList;
//    @ApiModelProperty(value = "进群原因")
//    private String reason;

}
