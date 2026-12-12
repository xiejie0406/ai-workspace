package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@ApiModel
@Data
@NoArgsConstructor
public class QaQuestionSaveParam {


    @ApiModelProperty(value = "题目id")
    private Long id;

    @NotBlank(message = "题目标题不能为空")
    @ApiModelProperty(value = "题目标题")
    private String title;

    @NotNull(message = "题目类型不能为空")
    @ApiModelProperty(value = "题目类型 1选择题 2判断题'")
    private Integer questionType;

    @NotBlank(message = "题目图片不能为空")
    @ApiModelProperty(value = "题目图片")
    private String questionImg;

    @NotBlank(message = "题目答案集合不能为空")
    @ApiModelProperty(value = "题目答案集合")
    private List<QaAnswerSaveParam> qaAnswerSaveParams;

}
