package com.ruoyi.mixun.integration;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.ruoyi.mixun.model.RechargeOrder;
import com.ruoyi.mixun.service.business.IRechargeOrderService;
import com.ruoyi.mixun.service.business.IUserWalletBalanceService;
import com.ruoyi.mixun.common.constant.FundSource;
import com.ruoyi.mixun.model.TaskDetail;
import com.ruoyi.mixun.service.business.TaskDetailDao;
import com.ruoyi.mixun.service.business.IUserinfoService;

/** 只确认本人的模拟订单；原订单快照、余额与流水在同一数据库事务内变更。 */
@Service("mixun.mockPaymentService") @MixunEnabled
public class MockPaymentService {
    public static final int MOCK_CHANNEL = 99;
    private final IRechargeOrderService orders;
    private final IUserWalletBalanceService wallets;
    private final TaskDetailDao tasks;
    private final IUserinfoService users;
    private final RechargeSuccessEffects effects;
    public MockPaymentService(IRechargeOrderService orders, IUserWalletBalanceService wallets, TaskDetailDao tasks, IUserinfoService users, RechargeSuccessEffects effects) { this.orders=orders; this.wallets=wallets; this.tasks=tasks; this.users=users; this.effects=effects; }
    @com.ruoyi.mixun.integration.MixunTransactional
    public Map<String,Object> confirm(Long uid, String orderId) {
        RechargeOrder order = owned(uid, orderId);
        if (Objects.equals(order.getRechargeStatus(),1)) return result(order,"PAID");
        if (!Objects.equals(order.getRechargeStatus(),0)) throw new IllegalStateException("订单已取消或状态不允许确认");
        int coin = number(order.getCoinAmount()), gift=number(order.getCashbackCoinAmount());
        if (coin < 0 || gift < 0 || (long)coin+gift > Integer.MAX_VALUE) throw new IllegalStateException("订单积分快照无效");
        if (!Objects.equals(order.getProductType(),1)) throw new IllegalStateException("当前演示支付暂不支持该商品，请选择积分商品");
        if (!wallets.doCreditWithLog(uid,coin,gift,0,order.getId(),FundSource.RECHARGE,"模拟充值，无真实资金支付")) throw new IllegalStateException("余额或流水更新失败");
        boolean updated=orders.update(new UpdateWrapper<RechargeOrder>().eq("id",order.getId()).eq("uid",uid).eq("recharge_status",0).eq("recharge_channel",MOCK_CHANNEL)
            .set("recharge_status",1).set("channel_order_no","MOCK-"+order.getRechargeId()).set("pay_time",LocalDateTime.now()).set("notify_time",LocalDateTime.now()));
        if (!updated) throw new IllegalStateException("订单状态冲突，已回滚本次入账");
        Long history=orders.getRechargeAmountByUid(uid,order.getId());
        long amount=Math.addExact(history==null?0L:history,order.getRechargeAmount()==null?0:order.getRechargeAmount());
        TaskDetail task=tasks.getEnrollReach(Math.toIntExact(amount),1);
        if(task!=null && !users.updateMemberLevel(uid,task.getLevel())) throw new IllegalStateException("会员等级更新失败，已回滚本次入账");
        boolean first=orders.count(new QueryWrapper<RechargeOrder>().eq("uid",uid).eq("recharge_status",1).ne("id",order.getId()))==0;
        effects.apply(order,first);
        return result(order,"PAID");
    }
    @com.ruoyi.mixun.integration.MixunTransactional
    public Map<String,Object> cancel(Long uid, String orderId) {
        RechargeOrder order=owned(uid,orderId);
        if (Objects.equals(order.getRechargeStatus(),2)) return result(order,"CANCELLED");
        if (!Objects.equals(order.getRechargeStatus(),0)) throw new IllegalStateException("已支付订单不能取消");
        if (!orders.update(new UpdateWrapper<RechargeOrder>().eq("id",order.getId()).eq("recharge_status",0).set("recharge_status",2))) throw new IllegalStateException("订单状态冲突");
        return result(order,"CANCELLED");
    }
    private RechargeOrder owned(Long uid,String orderId) {
        if(uid==null || orderId==null || orderId.isBlank()) throw new IllegalArgumentException("订单号不能为空");
        RechargeOrder order=orders.getOne(new QueryWrapper<RechargeOrder>().eq("recharge_id",orderId).eq("uid",uid).last("FOR UPDATE"));
        if(order==null || !Objects.equals(order.getUid(),uid) || !Objects.equals(order.getRechargeChannel(),MOCK_CHANNEL)) throw new IllegalArgumentException("模拟订单不存在或不属于当前用户");
        return order;
    }
    private static int number(Integer value) { return value==null?0:value; }
    private static Map<String,Object> result(RechargeOrder order,String status) { return Map.of("orderId",order.getRechargeId(),"paymentMode","MOCK","paymentStatus",status); }
}
