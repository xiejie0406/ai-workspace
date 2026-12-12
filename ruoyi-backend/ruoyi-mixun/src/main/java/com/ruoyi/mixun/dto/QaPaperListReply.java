package com.ruoyi.mixun.dto;

import com.ruoyi.mixun.common.utils.bean.BeanUtils;
import com.ruoyi.mixun.model.QaPaper;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@ApiModel
@NoArgsConstructor
public class QaPaperListReply extends QaPaper {

    @ApiModelProperty("问题集合")
    private List<QaQuestionListReply> qaQuestionListReplies;


    public static QaPaperListReply convert(QaPaper entity) {
        QaPaperListReply dto = new QaPaperListReply();
        BeanUtils.copyProperties(entity, dto);
        return dto;
    }

}
