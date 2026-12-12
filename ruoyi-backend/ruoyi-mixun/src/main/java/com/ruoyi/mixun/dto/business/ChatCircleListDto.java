package com.ruoyi.mixun.dto.business;

import com.ruoyi.mixun.model.ChatCircle;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@ApiModel
@NoArgsConstructor
public class ChatCircleListDto extends ChatCircle {

    @ApiModelProperty("圈子在线人数")
    private Integer onlineCount;

}
