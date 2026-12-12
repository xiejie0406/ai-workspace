package com.ruoyi.mixun.integration;
/** 余额统一按免费、充值、收益顺序扣减；避免溢出与负余额。 */
public record WalletDebitPlan(int free,int recharge,int revenue) {
    public static WalletDebitPlan calculate(int freeBalance,int rechargeBalance,int revenueBalance,int amount) {
        if (amount < 0 || freeBalance < 0 || rechargeBalance < 0 || revenueBalance < 0) throw new IllegalArgumentException("金额或余额无效");
        if ((long)freeBalance+rechargeBalance+revenueBalance < amount) throw new IllegalStateException("密币余额不足");
        int free=Math.min(freeBalance,amount), remainder=amount-free;
        int recharge=Math.min(rechargeBalance,remainder);
        return new WalletDebitPlan(free,recharge,remainder-recharge);
    }
}
