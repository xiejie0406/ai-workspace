package com.ruoyi.mixun.api;

import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.common.utils.DateUtil;
import com.ruoyi.mixun.constant.UserPunishType;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.model.UserAuthInfo;
import com.ruoyi.mixun.model.UserPunish;
import com.ruoyi.mixun.dto.business.UserAlipayBindingDTO;
import com.ruoyi.mixun.dto.business.UserAuthInfoDTO;
import com.ruoyi.mixun.exception.VerificationCodeNotMatchException;
import com.ruoyi.mixun.security.Crypto;
import com.ruoyi.mixun.service.business.IUserService;
import com.ruoyi.mixun.service.business.UserAlipayBindingService;
import com.ruoyi.mixun.service.business.UserAuthInfoService;
import com.ruoyi.mixun.service.business.UserPunishService;
import com.ruoyi.mixun.service.kafka.ChannelKafkaSendFacadeService;

import com.ruoyi.mixun.util.crypto.AESCrypto;
import com.ruoyi.mixun.util.sms.SmsService;
import com.ruoyi.mixun.vo.business.AliFaceParam;
import com.ruoyi.mixun.vo.business.RealNameAuthParam;
import com.ruoyi.mixun.vo.business.WithdrawAuthParam;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.Date;
import java.util.Map;
import java.util.Objects;

@Valid
@Slf4j
@Api(tags = "认证相关")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.SecurityApi")
@RequestMapping("/mixun/api/security")
public class SecurityApi extends BaseApi {
    @org.springframework.beans.factory.annotation.Value("${mixun.integrations.real-name-enabled:false}")
    private boolean realNameEnabled;
    @org.springframework.beans.factory.annotation.Value("${mixun.external.sms-enabled:false}")
    private boolean smsEnabled;


    @Autowired
    private IUserService userService;
    @Autowired
    private UserAuthInfoService userAuthInfoService;
    @Autowired
    private UserAlipayBindingService alipayBindingService;
    @Autowired
    private SmsService smsService;
    @Autowired
    private UserPunishService userPunishService;
    @Autowired
    private ChannelKafkaSendFacadeService channelKafkaSendFacadeService;

    @ApiOperation("获取支付宝绑定信息")
    @PostMapping("/alipayBind")
    public Result<UserAlipayBindingDTO> getAlipayBindingInfo(@RequestHeader Map<String, String> headers) {
        Long uid = userService.getUidByToken(getToken(headers));
        UserAlipayBindingDTO alipayBindingDTO = alipayBindingService.getBinding(uid);
        return Result.success(alipayBindingDTO);
    }


    /**
     * 真实姓名、身份证号码、支付宝账号、身份证正反面 审核
     *
     * @param headers
     * @param withdrawAuthParam
     * @return
     */
    @ApiOperation("实名认证和绑定支付宝和提现认证")
    @PostMapping("/withdrawAuth")
    public Result<Void> withdrawAuth(@RequestHeader Map<String, String> headers,
                                     @Valid @RequestBody WithdrawAuthParam withdrawAuthParam) throws Exception {
        if (!smsEnabled) return Result.failure("短信认证暂未启用");
        Long uid = userService.getUidByToken(getToken(headers));
        User user = userService.getById(uid);
        String mobile = user.getPhone();
        if (!smsService.check(mobile, withdrawAuthParam.getSmsCode())) {
            throw new VerificationCodeNotMatchException();
        }

        String alipayAccount = withdrawAuthParam.getAlipayAccount();
        alipayAccount = decrypt(alipayAccount, headers);
        String idCardNo = withdrawAuthParam.getIdCardNo();
        idCardNo = decrypt(idCardNo, headers);

        String realName = withdrawAuthParam.getRealName();
//        String frontImgUrl = withdrawAuthParam.getFrontImgUrl();
//        String backImgUrl = withdrawAuthParam.getBackImgUrl();
        Validate.notEmpty(realName, "真实姓名为空");
        Validate.notEmpty(idCardNo, "身份证号码为空");
        Validate.notEmpty(alipayAccount, "支付宝账号为空");
//        Validate.notEmpty(frontImgUrl, "身份证正面照片为空");
//        Validate.notEmpty(backImgUrl, "身份证反面照片为空");

        //是否被处罚
        UserPunish userPunish = new UserPunish();
        userPunish.setUid(uid);
        userPunish.setIdCard(idCardNo);
        userPunish.setEndTime(new Date());
        userPunish.setType(UserPunishType.PUBLISH_INFO);
        UserPunish recordByEntity = userPunishService.getRecordByEntity(userPunish);
        if (Objects.nonNull(recordByEntity)) {
            return Result.failure("违规使用，您的账号被限制发布信息，至" +
                    DateUtil.formatDateTime(recordByEntity.getEndTime()) + "恢复");
        }

        Boolean bindingResult = alipayBindingService.bind(uid, alipayAccount, realName);
        if (!bindingResult) {
            return Result.failure("绑定支付宝失败");
        }
        boolean authByRealName = userAuthInfoService.authByRealName(uid, realName, idCardNo, mobile);
        if (!authByRealName) {
            return Result.failure("真实姓名验证失败");
        }
        return authByRealName ? Result.success() : Result.failure("实名认证失败");
    }


    /**
     * 实名认证
     *
     * @param headers
     * @param realNameAuthParam
     * @return
     */
    @ApiOperation("认证能力（只读）")
    @PostMapping("/authCapabilities")
    public Result<Map<String, Object>> authCapabilities(@RequestHeader Map<String, String> headers) {
        Long uid = userService.getUidByToken(getToken(headers));
        if (uid == null || uid <= 0) return Result.failure("请先登录");
        boolean available = realNameEnabled && userAuthInfoService.isRealNameAuthAvailable();
        return Result.success(Map.of("realNameAuthAvailable", available, "notice", available
                ? "实名认证将提交至已配置的身份核验服务"
                : "实名认证暂未启用，当前不收集姓名和身份证信息"));
    }

    @ApiOperation("实名认证")
    @PostMapping("/realNameAuth")
    public Result<Void> realNameAuth(@RequestHeader Map<String, String> headers,
                                     @Valid @RequestBody RealNameAuthParam realNameAuthParam) throws Exception {
        if (!realNameEnabled) return Result.failure("实名认证暂未启用");
        log.info("SecurityApi.realNameAuth realNameAuthParam={}", realNameAuthParam);
        CommonParam commonParam = getCommonParam(headers);
        Long uid = userService.getUidByToken(getToken(headers));
        User user = userService.getById(uid);
        String mobile = user.getPhone();

        String idCardNo = realNameAuthParam.getIdCardNo();
        idCardNo = decrypt(idCardNo, headers);
//        TODO 身份证加密存储
        Crypto crypto = new AESCrypto();
        String idCardNoDb = crypto.encrypt(idCardNo);
        log.info("SecurityApi.realNameAuth idCardNo={}", idCardNo);
        String realName = realNameAuthParam.getRealName();
        Validate.notEmpty(realName, "真实姓名为空");
        Validate.notEmpty(idCardNo, "身份证号码为空");

        //是否被处罚
        UserPunish userPunish = new UserPunish();
        userPunish.setUid(uid);
        userPunish.setIdCard(idCardNoDb);
        userPunish.setEndTime(new Date());
        userPunish.setType(UserPunishType.PUBLISH_INFO);
        UserPunish recordByEntity = userPunishService.getRecordByEntity(userPunish);
        if (Objects.nonNull(recordByEntity)) {
            return Result.failure("违规使用，您的账号被限制发布信息，至" +
                    DateUtil.formatDateTime(recordByEntity.getEndTime()) + "恢复");
        }

        boolean authByRealName = userAuthInfoService.authByRealName(uid, realName, idCardNo, mobile);
        if (!authByRealName) {
            return Result.failure("真实姓名验证失败");
        }
        if (Objects.nonNull(commonParam) && commonParam.getPlatType() == 4) {
            channelKafkaSendFacadeService.sendKafkaChannelRealNameAuth(uid, commonParam, user);
        }

        return authByRealName ? Result.success() : Result.failure("实名认证失败");
    }


    @ApiOperation(value = "用户认证信息")
    @PostMapping("/userAuthInfo")
    public Result<UserAuthInfoDTO> userAuthInfo(@RequestHeader Map<String, String> headers) {
        try {
            Long uid = userService.getUidByToken(getToken(headers));
            User user = userService.getById(uid);
            if (user == null) {
                return Result.failure("用户不存在");
            }
//            根据id查询
            UserAuthInfo userAuthInfo = userAuthInfoService.getUserAuthInfo(uid);
            if (userAuthInfo == null) {
                return Result.failure("用户不存在认证信息");
            }
            UserAuthInfoDTO userAuthInfoDTO = UserAuthInfoDTO.build(user, userAuthInfo);
            return Result.success(userAuthInfoDTO);
        } catch (Exception e) {
            throw e;
        }
    }

    @ApiOperation(value = "阿里云人脸验证")
    @PostMapping("/aliCloudFaceVerification")
    public Result<Void> aliCloudFaceVerification(@RequestHeader Map<String, String> headers,@RequestBody AliFaceParam param) throws Exception {
        if (!realNameEnabled) return Result.failure("第三方人脸认证暂未启用");
        return Result.failure("当前环境未配置真实身份核验，不能标记实名认证通过");
    }

    /**
     * <b>description</b> :
     * <p>使用AK&amp;SK初始化账号Client</p>
     * @return Client
     *
     * @throws Exception
     */

}
