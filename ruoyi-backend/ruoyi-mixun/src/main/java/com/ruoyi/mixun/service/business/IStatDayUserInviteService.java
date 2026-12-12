package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.StatDayUserInvite;

import java.util.List;

public interface IStatDayUserInviteService extends IService<StatDayUserInvite> {


    public StatDayUserInvite getOne(StatDayUserInvite statDayUserInvite);

    public List<StatDayUserInvite> getList(StatDayUserInvite qaPaper);


}
