package com.ruoyi.mixun.dto.business;

import com.ruoyi.mixun.common.utils.bean.BeanUtils;
import com.ruoyi.mixun.model.QaAnswer;
import com.ruoyi.mixun.model.QaPaper;
import com.ruoyi.mixun.model.QaQuestion;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@ApiModel
@NoArgsConstructor
public class QaQuestionListReply extends QaQuestion {

    @ApiModelProperty("问题选项集合")
    private List<QaAnswer> qaAnswers;

    public static QaQuestionListReply convert(QaQuestion entity) {
        QaQuestionListReply dto = new QaQuestionListReply();
        BeanUtils.copyProperties(entity, dto);
        return dto;
    }

}
