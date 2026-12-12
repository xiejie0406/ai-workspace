package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.QaPaper;

public interface IQaPaperService extends IService<QaPaper> {


    public QaPaper getOne(QaPaper qaPaper);

}
