package com.ruoyi.mixun.dto.business;

import com.ruoyi.mixun.model.UserLookRecord;
import com.ruoyi.mixun.model.Userinfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
@ApiModel
public class UserLookRecordReplay extends UserLookRecord {
    @ApiModelProperty(value = "用户昵称")
    private String nickname;

    @ApiModelProperty(value = "用户头像")
    private String icon;

    @ApiModelProperty(value = "性别")
    private Userinfo userinfo;

}
