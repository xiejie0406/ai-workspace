package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import java.util.List;

@ApiModel
@Data
@NoArgsConstructor
public class QaPaperSaveParam {

    @ApiModelProperty(value = "问卷id")
    private Long id;

//    @NotNull(message = "通过达标率不能为空")
    @ApiModelProperty(value = "通过达标率")
    private Integer passRate;

    @NotNull(message = "题目集合不能为空")
    @ApiModelProperty(value = "题目集合")
    private List<QaQuestionSaveParam> qaQuestionSaveParams;

    @NotNull(message = "状态不能为空")
    @ApiModelProperty(value = "状态 0提交保存 1提交审核")
    private Integer status;


}
