package com.ruoyi.mixun.chat.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.chat.domain.Userinfo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 个人信息Service接口
 *
 * @author ruoyi
 * @date 2022-11-07
 */
public interface IUserinfoService extends IService<Userinfo> {

    public Userinfo selectByUid(Long uid);


}
