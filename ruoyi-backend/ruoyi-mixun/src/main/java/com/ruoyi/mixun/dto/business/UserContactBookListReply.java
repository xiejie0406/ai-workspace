package com.ruoyi.mixun.dto.business;

import com.ruoyi.mixun.model.UserContactBook;
import com.ruoyi.mixun.model.Userinfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@ApiModel
@NoArgsConstructor
public class UserContactBookListReply extends UserContactBook {

    @ApiModelProperty("用户信息")
    private Userinfo userinfo;

    @ApiModelProperty("作品数量")
    private Integer works;

    @ApiModelProperty("粉丝数量")
    private Integer Fans;
}
