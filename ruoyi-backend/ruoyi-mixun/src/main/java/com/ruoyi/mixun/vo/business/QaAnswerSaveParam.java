package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class QaAnswerSaveParam {

    @ApiModelProperty(value = "选项id")
    private Long id;

    @NotBlank(message = "选项内容不能为空")
    @ApiModelProperty(value = "选项内容，判断题对传yes，错传no")
    private String optionContent;

    @NotNull(message = "是否答案不能为空")
    @ApiModelProperty(value = "是否答案 1是0否")
    private Integer isAnswer;

}
