package com.ruoyi.mixun.api;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.dto.business.ConsumeListReply1;
import com.ruoyi.mixun.dto.business.RechargeListReply;
import com.ruoyi.mixun.dto.business.WalletInformationReply;
import com.ruoyi.mixun.security.UserTokenOperator;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.service.kafka.ChannelKafkaSendFacadeService;
import com.ruoyi.mixun.vo.business.*;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Api(tags = "钱包(充值下单提现)")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.WalletApi")
@RequestMapping("/mixun/api/wallet")
public class WalletApi extends BaseApi {

    @Autowired
    IUserService userService;
    @Autowired
    IUserWalletBalanceService userWalletBalanceService;
    @Autowired
    private UserTokenOperator userTokenOperator;
    @Autowired
    private UserAuthInfoService userAuthInfoService;
    @Autowired
    private ISettleWithdrawAuditService settleWithdrawAuditService;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private UserWalletLogDao userWalletLogDao;
    @Autowired
    private UserWalletLogDao walletLogDao;
    @Autowired
    private ChannelKafkaSendFacadeService channelKafkaSendFacadeService;


    @ApiOperation("充值下单")
    @PostMapping("/recharge")
    public Result<JSONObject> recharge(@RequestHeader Map<String, String> headers,
                                       @Valid @RequestBody RechargeRequest param) {

        Long uid = userService.getUidByToken(getToken(headers));
        CommonParam commonParam = getCommonParam(headers);
//        TODO 充值下单
        String resp = userWalletBalanceService.rechargeAggregate(uid, param, commonParam);
        if (StringUtils.isBlank(resp)) {
            return Result.failure("充值失败,请稍后再试");
        }
        JSONObject jsonObject = JSON.parseObject(resp);
        if (resp.equals("2")){
            return Result.failure("您已达到充值上限,请明日再试");
        }
        return Result.success(jsonObject);
    }


//    @ApiOperation("提现")
//    @PostMapping("/withdraw")
//    public Result<Void> withdraw(@RequestHeader Map<String, String> headers, @RequestBody WithdrawParam param) {
//        log.info("UserWalletApi.withdraw，headers={}，param", headers, param);
//
//        Long uid = userService.getUidByToken(getToken(headers));
//        Validate.notNull(param.getWithdrawRmb(), "提现金额为空");
//
//        Integer withdrawRmb = param.getWithdrawRmb();//单位分
//        Boolean result = userWalletBalanceService.withdraw(uid, withdrawRmb);
//
//        if (withdrawRmb == null || withdrawRmb < 5000) {
//            throw new CustomException("提现金额不能低于50元");
//        }
//        if (!result) {
//            return Result.failure("提现失败");
//        }
//        return Result.success();
//    }

    @ApiOperation("提现-单位元")
    @PostMapping("/withdrawV2")
    public Result<Void> withdrawV2(@RequestHeader Map<String, String> headers, @RequestBody WithdrawParam param) {
        com.ruoyi.mixun.integration.MockWithdrawService.validateAmount(param == null ? null : param.getWithdrawRmb());

        CommonParam commonParam = getCommonParam(headers);
        Long uid = userService.getUidByToken(getToken(headers));
        BigDecimal withdrawRmb = param.getWithdrawRmb();
        Validate.notNull(withdrawRmb, "提现金额为空");
        // 检查withdrawRmb是否为整数
        if (withdrawRmb.scale() > 0 && withdrawRmb.stripTrailingZeros().scale() > 0) {
            System.out.println("错误：提现金额必须是整数。");
        }

//        BigDecimal withdrawableIncome = param.getWithdrawableIncome();
//        if (Objects.nonNull(withdrawableIncome)){
//            if (withdrawableIncome.compareTo(withdrawRmb) < 0) {
//                return Result.failure("提现金额不足！");
//            }
//        }
        QueryWrapper<UserAuthInfo> infoQueryWrapper = new QueryWrapper<UserAuthInfo>().eq("uid", uid);
        UserAuthInfo userAuthInfo = userAuthInfoService.getOne(infoQueryWrapper);
        if (Objects.isNull(userAuthInfo)) {
            return Result.failure("请先完成实名认证!");
        }

        QueryWrapper<SettleWithdrawAudit> auditQueryWrapper = new QueryWrapper<SettleWithdrawAudit>().eq("uid", uid).orderByDesc("withdraw_time").last("limit 1");
        SettleWithdrawAudit one = settleWithdrawAuditService.getOne(auditQueryWrapper);
        if (Objects.nonNull(one)){
            if (one.getWithdrawStatus() ==0){
                return Result.failure("提现审核中，请稍后再试");
            }
        }
//        Integer withdrawRmb = param.getWithdrawRmb();
//        withdrawRmb =withdrawRmb * 1
        Boolean result = userWalletBalanceService.withdrawMiBao(uid, param);
//        TODO 提现下限
//        if (withdrawRmb == null || withdrawRmb < 5000) {
//            throw new CustomException("提现金额不能低于50元");
//        }
        if (!result) {
            return Result.failure("提现失败");
        }

        channelKafkaSendFacadeService.sendKafkaUserWithdraw(uid, withdrawRmb,commonParam);
        return Result.success();
    }


    @ApiOperation("查询提现明细-All")
    @PostMapping("/checkWithdrawalDetails")
    public Result<List<SettleWithdrawAudit>> checkWithdrawalDetails(@RequestHeader Map<String, String> headers) {
        log.info("UserWalletApi.checkWithdrawalDetails param");
        Long uid = userService.getUidByToken(getToken(headers));
        QueryWrapper<SettleWithdrawAudit> auditQueryWrapper = new QueryWrapper<>();
        auditQueryWrapper.eq("uid", uid).orderByDesc("update_time");

        List<SettleWithdrawAudit> list = settleWithdrawAuditService.list(auditQueryWrapper);
        return Result.success(list);
    }

    @ApiOperation("查询提现明细-单个")
    @PostMapping("/checkWithdrawalDetailsOne")
    public Result<SettleWithdrawAudit> checkWithdrawalDetailsOne(@RequestHeader Map<String, String> headers) {
        log.info("UserWalletApi.checkWithdrawalDetailsOne param");
        Long uid = userService.getUidByToken(getToken(headers));
        QueryWrapper<SettleWithdrawAudit> auditQueryWrapper = new QueryWrapper<>();
        auditQueryWrapper.eq("uid", uid).orderByDesc("update_time").last("limit 1");

        SettleWithdrawAudit one = settleWithdrawAuditService.getOne(auditQueryWrapper);
        return Result.success(one);
    }

    @ApiOperation("查询钱包信息")
    @PostMapping("/queryWalletInformation")
    public Result<WalletInformationReply> queryWalletInformation(@RequestHeader Map<String, String> headers) {
        log.info("UserWalletApi.queryWalletInformation ");
        Long uid = userService.getUidByToken(getToken(headers));
        UserWalletBalance userWalletBalance = userWalletBalanceService.getUserWallet(uid);
        WalletInformationReply walletInformationReply = new WalletInformationReply();

        BigDecimal secretMoneyDb = userWalletBalance.getSecretMoney();
        log.info("UserWalletApi.secretMoneyDb={}",secretMoneyDb);
        walletInformationReply.setSecretMoney(secretMoneyDb);

//        Integer logType = 2;
//        // 计算7天前的日期
//        LocalDate sevenDaysAgo = LocalDate.now().minusDays(7);
//        Date sevenDaysAgoDate = Date.from(sevenDaysAgo.atStartOfDay(ZoneId.systemDefault()).toInstant());
//        LambdaQueryWrapper<UserWalletLog> logLambdaQueryWrapper = new LambdaQueryWrapper<UserWalletLog>()
//                .eq(UserWalletLog::getUid, uid)
//                .eq(Objects.nonNull(logType), UserWalletLog::getLogType, logType)
//                .eq(UserWalletLog::getDetailType,4)
//                .gt(UserWalletLog::getCreateAt, sevenDaysAgoDate).orderByDesc(UserWalletLog::getCreateAt);

//        LambdaQueryWrapper<UserWalletLog> logLambdaQueryWrapper = new LambdaQueryWrapper<UserWalletLog>()
//                .eq(UserWalletLog::getUid, uid)
//                .eq(Objects.nonNull(logType), UserWalletLog::getLogType, logType)
//                .gt(UserWalletLog::getCreateAt, sevenDaysAgoDate).orderByDesc(UserWalletLog::getCreateAt);
//        List<UserWalletLog> list = walletLogDao.list(logLambdaQueryWrapper);
//        // 打印 list 的大小和内容
////        log.info("UserWalletApi.List size before removing first element: {}", list.size());
////        log.info("UserWalletApi.List content before removing first element: {}", list);
//        QueryWrapper<SettleWithdrawAudit> auditQueryWrapper = new QueryWrapper<SettleWithdrawAudit>().eq("uid", uid).orderByDesc("withdraw_time").last("limit 1");
//        SettleWithdrawAudit one = settleWithdrawAuditService.getOne(auditQueryWrapper);
//        if (Objects.nonNull(one)){
//            if (one.getWithdrawStatus() == 0){
//                // 去掉第一条记录
//                if (list != null && !list.isEmpty()) {
//                    list.remove(0);
//                }
//            }
//        }
//        // 使用Stream API优化循环计算总金额
//        BigDecimal totalMoney = list.stream()
//                // 添加过滤操作，排除secretMoney为null的情况
//                .filter(userWalletLog -> userWalletLog.getSecretMoney() != null)
//                .map(UserWalletLog::getSecretMoney)
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//        log.info("UserWalletApi.totalMoney={}",totalMoney);

        User user = userService.getById(uid);
        Integer focusRewards = user.getFocusRewards();
        if (Objects.isNull(focusRewards)){
            focusRewards =0;
        }
        // 设置可提现收入
        BigDecimal subtract = secretMoneyDb.subtract(BigDecimal.valueOf(focusRewards));
        walletInformationReply.setWithdrawableIncome(subtract);
//        log.info("UserWalletApi.subtract={}",subtract);
        return Result.success(walletInformationReply);
    }


    @ApiOperation("取消提现")
    @PostMapping("/cancelWithdrawal")
    @com.ruoyi.mixun.integration.MixunTransactional
    public Result<Void> cancelWithdrawal(@RequestHeader Map<String, String> headers, @RequestBody WithdrawalOrderIdParam param) {
        Long uid=userService.getUidByToken(getToken(headers));
        mockWithdrawals.cancel(uid,param == null ? null : param.getId());
        return Result.success();
    }


    @ApiOperation("获取充值记录-订单记录")
    @PostMapping("/recharge/list")
    public Result<RechargeListReply> listRechargeOrders(@RequestHeader Map<String, String> headers,
                                                        @RequestBody RechargeListRequest param) {


        String token = getToken(headers);
        Long uid = userTokenOperator.getUidByToken(token);

        return Result.success(userWalletBalanceService.listRechargeOrders(uid, param.getPage(), param.getSize()));
    }


    @ApiOperation("获取消费记录-钱包日志V2-区分收入支出提现")
    @PostMapping("/consume/list")
    public Result<ConsumeListReply1> listConsumeDetailsByType(@RequestHeader Map<String, String> headers,
                                                              @RequestBody ConsumeListRequest param) {

        String token = getToken(headers);
        Long uid = userTokenOperator.getUidByToken(token);
        return Result.success(userWalletBalanceService.listConsumeDetailsByType(uid, param));
    }

//    @ApiOperation("获取消费记录-钱包日志")
//    @PostMapping("/consume/list")
//    public Result<ConsumeListReply> listConsumeDetails(@RequestHeader Map<String, String> headers,
//                                                       @RequestBody ConsumeListRequest param) {
//        log.info("UserWalletApi.withdraw，listConsumeDetails={}，param", headers, param);
//        String token = getToken(headers);
//        Long uid = userTokenOperator.getUidByToken(token);
//        return Result.success(userWalletBalanceService.listConsumeDetails(uid, param.getPage(), param.getSize()));
//    }




    @Autowired private com.ruoyi.mixun.integration.MockPaymentService mockPayments;
    @PostMapping("/mock-confirm")
    public Result<java.util.Map<String,Object>> mockConfirm(@RequestHeader Map<String,String> headers,@RequestBody Map<String,String> input) {
        return Result.success(mockPayments.confirm(userService.getUidByToken(getToken(headers)),input.get("orderId")));
    }
    @PostMapping("/mock-cancel")
    public Result<java.util.Map<String,Object>> mockCancel(@RequestHeader Map<String,String> headers,@RequestBody Map<String,String> input) {
        return Result.success(mockPayments.cancel(userService.getUidByToken(getToken(headers)),input.get("orderId")));
    }
    @Autowired private com.ruoyi.mixun.integration.MockWithdrawService mockWithdrawals;
    @PostMapping("/mock-withdraw")
    public Result<java.util.Map<String,Object>> mockWithdraw(@RequestHeader Map<String,String> headers,@RequestBody WithdrawParam param) {
        com.ruoyi.mixun.integration.MockWithdrawService.validateAmount(param == null ? null : param.getWithdrawRmb());
        Long uid=userService.getUidByToken(getToken(headers));
        param.setWithdrawChannel(99); param.setAccount("MOCK:"+uid);
        if(!userWalletBalanceService.withdrawMiBao(uid,param)) return Result.failure("模拟提现申请失败，请检查成熟收益、余额和待审核申请");
        return Result.success(java.util.Map.of("paymentMode","MOCK","withdrawStatus","PENDING"));
    }
}
