package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.QaQuestion;
import com.ruoyi.mixun.mapper.QaQuestionMapper;
import com.ruoyi.mixun.service.business.IQaQuestionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.IQaQuestionServiceImpl")
public class IQaQuestionServiceImpl extends ServiceImpl<QaQuestionMapper, QaQuestion> implements IQaQuestionService {

    @Autowired
    private QaQuestionMapper qaQuestionMapper;

    @Override
    public List<QaQuestion> getList(QaQuestion qaQuestion){
        LambdaQueryWrapper<QaQuestion> queryWrapper1 = Wrappers.lambdaQuery();
        queryWrapper1.eq(QaQuestion::getUid, qaQuestion.getUid());
        queryWrapper1.eq(QaQuestion::getPaperId, qaQuestion.getPaperId());
        return super.list(queryWrapper1);
    }
}
