package com.ruoyi.mixun.integration;
import org.junit.jupiter.api.Test;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.service.kafka.ChannelKafkaSendFacadeService;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class RechargeSuccessEffectsTest {
    @Test void firstRechargeRecordsEventAndDurableChannelMessage(){var events=mock(IEventTrackLogService.class);var users=mock(IUserService.class);var channel=mock(ChannelKafkaSendFacadeService.class);var order=new RechargeOrder();order.setUid(1L);order.setRechargeId("TEST-FIRST");var user=new User();user.setUid(1L);when(users.getById(1L)).thenReturn(user);when(events.save(any(EventTrackLog.class))).thenReturn(true);new RechargeSuccessEffects(events,users,channel).apply(order,true);verify(events).save(any(EventTrackLog.class));verify(channel).sendKafkaUserRecharge(order,user);}
    @Test void subsequentRechargeDoesNotRepeatFirstEvent(){var events=mock(IEventTrackLogService.class);var users=mock(IUserService.class);var channel=mock(ChannelKafkaSendFacadeService.class);var order=new RechargeOrder();order.setUid(1L);var user=new User();when(users.getById(1L)).thenReturn(user);new RechargeSuccessEffects(events,users,channel).apply(order,false);verifyNoInteractions(events);verify(channel).sendKafkaUserRecharge(order,user);}
}
