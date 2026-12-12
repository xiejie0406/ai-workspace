package com.ruoyi.mixun.integration;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.Objects;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.service.business.ISettleWithdrawAuditService;
import com.ruoyi.mixun.service.business.IUserWalletBalanceService;
import com.ruoyi.mixun.service.business.UserWalletLogDao;
/** 取消与模拟审核锁同一申请，防越权、重复返还以及取消/审核竞争。 */
@Service("mixun.mockWithdrawService") @MixunEnabled
public class MockWithdrawService {
    private final ISettleWithdrawAuditService audits;private final IUserWalletBalanceService wallets;private final UserWalletLogDao logs;
    public MockWithdrawService(ISettleWithdrawAuditService audits,IUserWalletBalanceService wallets,UserWalletLogDao logs){this.audits=audits;this.wallets=wallets;this.logs=logs;}
    @MixunTransactional public void cancel(Long uid,Long id){
        SettleWithdrawAudit audit=locked(id);
        if(uid==null||!Objects.equals(uid,audit.getUid()))throw new IllegalArgumentException("提现申请不存在或不属于当前用户");
        if(Integer.valueOf(5).equals(audit.getWithdrawStatus()))return;
        if(!Integer.valueOf(0).equals(audit.getWithdrawStatus()))throw new IllegalStateException("提现状态已变化，不能取消");
        BigDecimal amount=audit.getCrystalAmount();validateAmount(amount);
        UserWalletBalance wallet=wallets.getOne(new QueryWrapper<UserWalletBalance>().eq("uid",uid).last("FOR UPDATE"));
        if(wallet==null||wallet.getSecretMoney()==null)throw new IllegalStateException("钱包不存在或余额无效");
        if(!audits.update(new UpdateWrapper<SettleWithdrawAudit>().eq("id",id).eq("uid",uid).eq("withdraw_status",0).set("withdraw_status",5).set("update_time",new Date())))throw new IllegalStateException("申请状态冲突");
        if(!wallets.update(new UpdateWrapper<UserWalletBalance>().eq("uid",uid).eq("secret_money",wallet.getSecretMoney()).set("secret_money",wallet.getSecretMoney().add(amount))))throw new IllegalStateException("余额更新失败");
        UserWalletLog entry=new UserWalletLog();entry.setUid(uid);entry.setRelatedId(id);entry.setLogType(2);entry.setDetailType(4);entry.setDetailDesc("取消模拟提现，返还冻结收益");entry.setSecretMoney(amount);entry.setCreateAt(LocalDateTime.now());
        if(!logs.save(entry))throw new IllegalStateException("取消流水保存失败，已回滚");
    }
    @MixunTransactional public void approve(Long id){
        SettleWithdrawAudit audit=locked(id);
        if(Integer.valueOf(1).equals(audit.getWithdrawStatus())&&audit.getTradeNo()!=null&&audit.getTradeNo().startsWith("MOCK-"))return;
        if(!Integer.valueOf(0).equals(audit.getWithdrawStatus()))throw new IllegalStateException("申请状态已变化，不能模拟出款");
        if(!Integer.valueOf(99).equals(audit.getWithdrawChannel())) throw new IllegalStateException("仅支持模拟渠道提现，不处理历史真实渠道申请");
        validateAmount(audit.getCrystalAmount());validateAmount(audit.getRmbAmount());
        if(!audits.update(new UpdateWrapper<SettleWithdrawAudit>().eq("id",id).eq("withdraw_status",0).set("withdraw_status",1).set("trade_no","MOCK-"+id).set("update_time",new Date())))throw new IllegalStateException("申请状态冲突");
    }
    private SettleWithdrawAudit locked(Long id){if(id==null)throw new IllegalArgumentException("请选择提现申请");SettleWithdrawAudit value=audits.getOne(new QueryWrapper<SettleWithdrawAudit>().eq("id",id).last("FOR UPDATE"));if(value==null)throw new IllegalArgumentException("提现申请不存在");return value;}
    public static void validateAmount(BigDecimal value){if(value==null||value.signum()<=0||value.stripTrailingZeros().scale()>0)throw new IllegalArgumentException("提现金额必须为正整数");}
}
