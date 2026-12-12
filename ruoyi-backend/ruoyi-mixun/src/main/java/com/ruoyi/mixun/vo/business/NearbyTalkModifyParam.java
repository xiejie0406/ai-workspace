package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class NearbyTalkModifyParam {

    @ApiModelProperty(value = "说说id，修改时必传")
    private Long id;



    @ApiModelProperty(value = " 1 设置仅自己可见，默认不传")
    private Integer onlyOneself;

    @ApiModelProperty(value = "1 仅粉丝可见，默认不传")
    private Integer onlyFans;

    @ApiModelProperty(value = "圈子id，默认不传")
    private String onlyCircle;

    @ApiModelProperty(value = "会员等级几级以上可见 ")
    private Integer memberLevel;

    @ApiModelProperty(value = "不给谁看 uid数组")
    private String notAnyoneSee;

    @ApiModelProperty(value = "部分可见 uid数组")
    private String anyoneSee;

    private Integer open;
}
