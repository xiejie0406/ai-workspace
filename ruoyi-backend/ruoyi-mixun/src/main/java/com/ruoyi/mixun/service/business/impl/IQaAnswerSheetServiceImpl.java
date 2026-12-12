package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.QaAnswer;
import com.ruoyi.mixun.model.QaAnswerSheet;
import com.ruoyi.mixun.mapper.QaAnswerMapper;
import com.ruoyi.mixun.mapper.QaAnswerSheetMapper;
import com.ruoyi.mixun.service.business.IQaAnswerService;
import com.ruoyi.mixun.service.business.IQaAnswerSheetService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.IQaAnswerSheetServiceImpl")
public class IQaAnswerSheetServiceImpl extends ServiceImpl<QaAnswerSheetMapper, QaAnswerSheet> implements IQaAnswerSheetService {

    @Autowired
    private QaAnswerSheetMapper qaAnswerMapper;


}
