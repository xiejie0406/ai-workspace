package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.QaQuestion;

import java.util.List;

public interface IQaQuestionService extends IService<QaQuestion> {


    public List<QaQuestion> getList(QaQuestion qaQuestion);
}
