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
public class QaAnswerSheetSaveParam {

    @NotNull(message = "问卷id不能为空")
    @ApiModelProperty(value = "问卷id")
    private Long qaPaperId;

    @NotNull(message = "题目集合不能为空")
    @ApiModelProperty(value = "题目集合")
    private List<QaQuestionParam> qaQuestionParamList;


    @Data
    @ApiModel
    @NoArgsConstructor
    public static class QaQuestionParam {
        @NotNull(message = "题目id不能为空")
        @ApiModelProperty(value = "题目id")
        private Long qaQuestionId;

        @NotNull(message = "题目集合不能为空")
        @ApiModelProperty(value = "题目集合")
        private List<QaAnswerParam> qaAnswerParamList;


        @Data
        @ApiModel
        @NoArgsConstructor
        public static class QaAnswerParam {
            @NotNull(message = "选项答案id不能为空")
            @ApiModelProperty(value = "选项答案id")
            private Long qaAnswerId;
        }
    }


}
