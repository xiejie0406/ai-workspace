package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;
import java.util.Set;

@Data
@NoArgsConstructor
@ToString
public class UserComplainGroupParam implements Serializable {

    @ApiModelProperty("被举报人群聊id或者圈子id")
    private Long groupId;

    @ApiModelProperty("举报原因集合")
//    private Set<String> reasonIds;
    private Set<String> reason;

    @ApiModelProperty("举报内容")
    private String detail;

    @ApiModelProperty("相关图片url地址")
    private String img;

    @ApiModelProperty("相关聊天记录")
    private String chatMsg;



}
