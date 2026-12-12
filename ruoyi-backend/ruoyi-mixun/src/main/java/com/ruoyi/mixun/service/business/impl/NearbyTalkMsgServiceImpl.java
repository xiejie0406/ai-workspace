package com.ruoyi.mixun.service.business.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.conditions.query.QueryChainWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.NearbyTalkMsg;
import com.ruoyi.mixun.mapper.NearbyTalkMsgMapper;
import com.ruoyi.mixun.service.business.INearbyTalkMsgService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.NearbyTalkMsgServiceImpl")
public class NearbyTalkMsgServiceImpl extends ServiceImpl<NearbyTalkMsgMapper, NearbyTalkMsg> implements INearbyTalkMsgService {

    @Override
    public List<NearbyTalkMsg> getList(NearbyTalkMsg nearbyTalk) {
        LambdaQueryWrapper<NearbyTalkMsg> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(Objects.nonNull(nearbyTalk.getUid()), NearbyTalkMsg::getUid, nearbyTalk.getUid());
        queryWrapper.ge(Objects.nonNull(nearbyTalk.getUnreadNum()), NearbyTalkMsg::getUnreadNum, nearbyTalk.getUnreadNum());
        queryWrapper.eq(Objects.nonNull(nearbyTalk.getStatus()), NearbyTalkMsg::getStatus, nearbyTalk.getStatus());
        queryWrapper.eq(Objects.nonNull(nearbyTalk.getMsgType()), NearbyTalkMsg::getMsgType, nearbyTalk.getMsgType());
        queryWrapper.orderByDesc(NearbyTalkMsg::getCreateTime);
        return list(queryWrapper);
    }

    @Override
    public List<NearbyTalkMsg> getPageByMsg(NearbyTalkMsg nearbyTalk, Integer page, Integer size, List<Long> idList) {
        QueryChainWrapper<NearbyTalkMsg> like = this.query()
                .select("*")
                .eq(Objects.nonNull(nearbyTalk.getUid()), "uid", nearbyTalk.getUid())
                .eq(Objects.nonNull(nearbyTalk.getRelatedUid()), "related_uid", nearbyTalk.getRelatedUid())
                .eq(Objects.nonNull(nearbyTalk.getStatus()), "status", nearbyTalk.getStatus())
                .eq(Objects.nonNull(nearbyTalk.getMsgType()), "msg_type", nearbyTalk.getMsgType())
                .in(CollUtil.isNotEmpty(idList),"id", idList)
                .orderByDesc("id");

        if(CollUtil.isNotEmpty(idList)){
            for (Long id : idList) {
                NearbyTalkMsg nearbyTalkNew = new NearbyTalkMsg();
                nearbyTalkNew.setStatus(1);
                LambdaQueryWrapper<NearbyTalkMsg> queryWrapper = Wrappers.lambdaQuery();
                queryWrapper.eq(NearbyTalkMsg::getId, id);
                queryWrapper.eq(NearbyTalkMsg::getUid, nearbyTalk.getUid());
                update(nearbyTalkNew, queryWrapper);
            }
        }
        return like.page(new Page<>(page, size)).getRecords();
    }

    @Override
    public List<NearbyTalkMsg> getPageByMsgType(NearbyTalkMsg nearbyTalkMsg, Integer page, Integer size, List<Long> idList) {
        QueryChainWrapper<NearbyTalkMsg> like = this.query()
                .select("*")
                .eq(Objects.nonNull(nearbyTalkMsg.getUid()), "uid", nearbyTalkMsg.getUid())
                .eq(Objects.nonNull(nearbyTalkMsg.getMsgType()), "msg_type", nearbyTalkMsg.getMsgType())
                .eq(Objects.nonNull(nearbyTalkMsg.getStatus()), "status", nearbyTalkMsg.getStatus())
                .in(CollUtil.isNotEmpty(idList),"id", idList)
                .orderByDesc("id");

        if(CollUtil.isNotEmpty(idList)){
            for (Long id : idList) {
                NearbyTalkMsg nearbyTalkNew = new NearbyTalkMsg();
                nearbyTalkNew.setStatus(1);
                LambdaQueryWrapper<NearbyTalkMsg> queryWrapper = Wrappers.lambdaQuery();
                queryWrapper.eq(NearbyTalkMsg::getId, id);
                queryWrapper.eq(NearbyTalkMsg::getUid, nearbyTalkMsg.getUid());
                update(nearbyTalkNew, queryWrapper);
            }
        }
        return like.page(new Page<>(page, size)).getRecords();
    }


}
