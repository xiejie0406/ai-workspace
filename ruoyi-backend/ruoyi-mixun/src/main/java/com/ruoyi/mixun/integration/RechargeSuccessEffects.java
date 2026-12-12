package com.ruoyi.mixun.integration;
import java.util.Date;
import org.springframework.stereotype.Service;
import com.ruoyi.mixun.model.EventTrackLog;
import com.ruoyi.mixun.model.RechargeOrder;
import com.ruoyi.mixun.constant.EventTypeEnum;
import com.ruoyi.mixun.service.business.IEventTrackLogService;
import com.ruoyi.mixun.service.business.IUserService;
import com.ruoyi.mixun.service.kafka.ChannelKafkaSendFacadeService;
/** 原充值成功后的有效衍生业务；订单状态门控保证只调用一次。 */
@Service("mixun.rechargeSuccessEffects") @MixunEnabled
public class RechargeSuccessEffects {
    private final IEventTrackLogService events;private final IUserService users;private final ChannelKafkaSendFacadeService channel;
    public RechargeSuccessEffects(IEventTrackLogService events,IUserService users,ChannelKafkaSendFacadeService channel){this.events=events;this.users=users;this.channel=channel;}
    public void apply(RechargeOrder order,boolean first){
        var user=users.getById(order.getUid());if(user==null)throw new IllegalStateException("订单会员不存在");
        if(first){
            EventTrackLog event=new EventTrackLog();event.setUid(order.getUid());event.setEventType(EventTypeEnum.first_recharge.getType());event.setEventName(EventTypeEnum.first_recharge.getName());event.setPageFrom("MOCK:"+order.getRechargeId());event.setAppId(order.getMiniAppId());event.setPlatType(order.getPlatType());event.setCh(order.getCh());event.setIp(order.getRechargeIp());event.setTime(new Date());
            if(!events.save(event))throw new IllegalStateException("首充事件记录失败，已回滚入账");
        }
        channel.sendKafkaUserRecharge(order,user);
    }
}
