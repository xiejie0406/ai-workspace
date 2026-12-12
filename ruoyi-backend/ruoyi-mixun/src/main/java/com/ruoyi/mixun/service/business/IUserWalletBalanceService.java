package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.constant.FundSource;
import com.ruoyi.mixun.model.UserWalletBalance;
import com.ruoyi.mixun.dto.business.ConsumeListReply;
import com.ruoyi.mixun.dto.business.ConsumeListReply1;
import com.ruoyi.mixun.dto.business.RechargeListReply;
import com.ruoyi.mixun.vo.business.ConsumeListRequest;
import com.ruoyi.mixun.vo.business.RechargeRequest;
import com.ruoyi.mixun.vo.business.WithdrawParam;

import java.time.LocalDateTime;

public interface IUserWalletBalanceService extends IService<UserWalletBalance> {


    public Boolean initBalance(Long uid);

    public Boolean doRecharge(Long uid, Long relatedId, FundSource fundSource, Integer coinAmount, Integer freeCoinAmount, Integer freeRevenueAmount);

    public Boolean doCreditWithLog(Long uid, Integer deltaCoinAmount, Integer deltaFreeCoinAmount,
                                   Integer deltaRevenueCoinAmount, Long relatedId, FundSource fundSource, String detailDesc);

    public UserWalletBalance getUserWalletForceMaster(Long uid);

    public UserWalletBalance getUserWallet(Long uid);

    public UserWalletBalance getUserWallet(Long uid, Boolean forceMaster);

    public String rechargeAggregate(Long uid, RechargeRequest rechargeParam, CommonParam commonParam);


    public Boolean addFreePoints(Long uid, Integer delta);

    public Boolean handleRechargeSuccess(String rechargeId, String channelOrderNo, LocalDateTime payTime, LocalDateTime notifyTime, Integer rechargeChannel, String mchId, String appId);

    public Boolean withdraw(Long uid, Integer withdrawRmb);

    public Boolean addCrystalAmount(Long uid, Integer delta);

    public RechargeListReply listRechargeOrders(Long uid, Integer page, Integer size);

    public ConsumeListReply listConsumeDetails(Long uid, Integer page, Integer size);

    public Integer checkPaid(Long uid);

    Integer aggregatePayment(Long uid, Integer consumePints,String reason,Integer detailType) throws InterruptedException;
    void addAggregatePayment(Long uid, Integer consumePints,String reason,Integer detailType) throws InterruptedException;

    ConsumeListReply1 listConsumeDetailsByType(Long uid, ConsumeListRequest param);

    Boolean withdrawMiBao(Long uid, WithdrawParam param);
}
