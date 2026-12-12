package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.ChatCircle;

import java.util.List;


public interface IChatCircleService extends IService<ChatCircle> {


    public List<ChatCircle> getList(ChatCircle chatCircle);

    public List<ChatCircle> getPage(ChatCircle chatCircle, Integer page, Integer size);

}
