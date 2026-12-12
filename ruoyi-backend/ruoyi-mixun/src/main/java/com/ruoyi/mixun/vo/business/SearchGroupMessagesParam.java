package com.ruoyi.mixun.vo.business;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import java.util.Date;

@ApiModel
@Data
@NoArgsConstructor
public class SearchGroupMessagesParam extends PageParamRequest{

//    @NotBlank(message = "经度不能为空")
//    @ApiModelProperty(value = "经度")
//    private String longitude;

//    @NotBlank(message = "纬度不能为空")
//    @ApiModelProperty(value = "纬度")
//    private String latitude;

    @NotNull(message = "聊天空间ID")
    @ApiModelProperty(value = "聊天空间ID")
    private Long groupId;

    @ApiModelProperty(value = "搜类型：1日期  2群成员  3图片、视频查找")
    private Long searchType;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date time;

    @ApiModelProperty(value = "按成员")
    private Long uid;

}
