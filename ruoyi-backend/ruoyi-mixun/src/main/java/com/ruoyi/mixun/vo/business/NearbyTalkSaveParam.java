package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;

@ApiModel
@Data
@NoArgsConstructor
public class NearbyTalkSaveParam {

    @ApiModelProperty(value = "说说id，修改时必传")
    private Long id;


    @NotBlank(message = "说说内容不能为空")
    @ApiModelProperty(value = "说说内容")
    private String content;

    @ApiModelProperty(value = "说说图片，多张图片逗号隔开")
    private String img;

//    @NotBlank(message = "地区不能为空")
    @ApiModelProperty(value = "发表地址")
    private String address;

    @ApiModelProperty(value = "经度")
    private String longitude;

    @ApiModelProperty(value = "纬度")
    private String latitude;

    @ApiModelProperty(value = "公开 0不公开")
    private Integer open;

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

    @ApiModelProperty(value = "是否关闭打赏 1是，默认不传")
    private Integer turnOffRewards;


}
