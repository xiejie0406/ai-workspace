package com.ruoyi.mixun.chat.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.chat.constant.FundSource;
import com.ruoyi.mixun.chat.domain.UserWalletBalance;

public interface IUserWalletBalanceService extends IService<UserWalletBalance> {

    public void aggregatePayment(Long uidFrom, Long relationUid, Integer consumePints) throws Exception;

    public UserWalletBalance getUserWallet(Long uid, Boolean forceMaster);

    public UserWalletBalance getUserWalletForceMaster(Long uid);

    public UserWalletBalance getUserWallet(Long uid);

    public Boolean doCreditWithLog(Long uid, Integer deltaCoinAmount, Integer deltaFreeCoinAmount,
                                   Integer deltaRevenueCoinAmount, Long relatedId, FundSource fundSource, String detailDesc);

    public Boolean doRecharge(Long uid, Long relatedId, FundSource fundSource, Integer coinAmount, Integer freeCoinAmount, Integer freeRevenueAmount);

}
