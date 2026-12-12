package com.ruoyi.mixun.dto.business;

import com.ruoyi.mixun.model.Userinfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * @Author: 
 * @Description: 
 * @Date: 2022/8/20 14:48
 */
@ApiModel
@Data
@NoArgsConstructor
@ToString
public class UserNewFocusReply {
    @ApiModelProperty("用户信息")
    private Userinfo userinfo;

    @ApiModelProperty(value = "公开作品数")
    private Integer worksNum;

    @ApiModelProperty(value = "粉丝数")
    private Integer Count;

    @ApiModelProperty(value = "新增粉丝数")
    private Integer fanNum;

    @ApiModelProperty(value = "收益密宝")
    private Integer secretMoney;
}
