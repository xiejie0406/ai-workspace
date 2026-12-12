package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import java.util.List;

@ApiModel
@Data
@NoArgsConstructor
public class NearbyTalkParam {

    @NotNull(message = "说说id不能为空")
    @ApiModelProperty(value = "说说id")
    private Long id;

    @ApiModelProperty(value = "用户id集合")
    private List<Long> uids;

    @ApiModelProperty(value = "经度")
    private Double longitude;

    @ApiModelProperty(value = "纬度")
    private Double latitude;
}
