package com.ruoyi.mixun.vo.business;

import com.ruoyi.mixun.constant.EventTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class EventTrackParam {

    @NotBlank(message = "事件页面入口不能为空")
    @ApiModelProperty(value = "事件页面入口")
    private String pageFrom;

    @NotNull(message = "事件类型不能为空")
    @ApiModelProperty(value = "事件类型")
    private EventTypeEnum eventType;
}
