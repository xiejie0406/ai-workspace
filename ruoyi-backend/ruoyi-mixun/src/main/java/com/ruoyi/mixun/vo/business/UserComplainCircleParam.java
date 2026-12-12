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
public class UserComplainCircleParam implements Serializable {

    @ApiModelProperty("圈子id或者说说id")
    private Long id;

    @ApiModelProperty("举报原因集合")
//    private Set<String> reasonIds;
    private Set<String> reason;

    @ApiModelProperty("举报内容")
    private String detail;

    @ApiModelProperty("相关图片url地址")
    private String img;

}
