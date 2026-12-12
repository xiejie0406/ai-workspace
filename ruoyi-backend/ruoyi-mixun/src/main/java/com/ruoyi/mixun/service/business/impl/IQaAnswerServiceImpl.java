package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.QaAnswer;
import com.ruoyi.mixun.mapper.QaAnswerMapper;
import com.ruoyi.mixun.service.business.IQaAnswerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.IQaAnswerServiceImpl")
public class IQaAnswerServiceImpl extends ServiceImpl<QaAnswerMapper, QaAnswer> implements IQaAnswerService {

    @Autowired
    private QaAnswerMapper qaAnswerMapper;


}
