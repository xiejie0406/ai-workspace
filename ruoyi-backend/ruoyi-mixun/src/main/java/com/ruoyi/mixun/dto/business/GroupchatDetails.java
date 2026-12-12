package com.ruoyi.mixun.dto.business;

import com.ruoyi.mixun.model.ChatGroup;
import com.ruoyi.mixun.model.Userinfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@ApiModel
@NoArgsConstructor
public class GroupchatDetails extends ChatGroup {

//    @ApiModelProperty(value = "所有群成员头像" )
//    private List<String> imgs;
//    @ApiModelProperty(value = "所有群成员昵称" )
//    private List<String> nickNames;

    @ApiModelProperty("用户信息")
    private List<Userinfo> userinfos;
}
