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
public class UserComplainParam implements Serializable {

    @ApiModelProperty("被举报人uid")
    private Long reportedUid;
    @ApiModelProperty("举报原因id集合")
//    private Set<String> reasonIds;
    private Set<String> reasonIds;
//    private List<String> images;
    @ApiModelProperty("举报内容")
    private String detail;
    @ApiModelProperty("是否拉入黑名单")
    private Boolean addBlacklist;
}
