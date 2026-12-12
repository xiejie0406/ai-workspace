package com.ruoyi.mixun.vo.business;

import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class ChatUserListTopParam {

    /** 联系uid */
    @ApiModelProperty("联系的用户id")
    @Excel(name = "联系uid")
    private Long relatedUid;

    @ApiModelProperty("群聊id")
    private Long groupId;

    @ApiModelProperty("置顶条件 1置顶 0取消置顶")
    private Integer topCondition;
}
