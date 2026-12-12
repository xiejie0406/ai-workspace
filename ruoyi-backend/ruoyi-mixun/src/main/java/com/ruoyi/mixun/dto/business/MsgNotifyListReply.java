package com.ruoyi.mixun.dto.business;

import com.ruoyi.mixun.model.MsgNotify;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@ApiModel
@NoArgsConstructor
public class MsgNotifyListReply {

    @ApiModelProperty("是否有未读")
    private Boolean isUnRead;
    @ApiModelProperty("消息集合")
    private List<MsgNotify> msgNotifyList;

}
