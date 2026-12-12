package com.ruoyi.mixun.api;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.ruoyi.mixun.integration.LocalLockTemplate.LockInfo;
import com.ruoyi.mixun.integration.LocalLockTemplate;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.common.utils.DateUtil;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.mixun.common.utils.bean.BeanUtils;
import com.ruoyi.mixun.common.utils.ip.IpLocationUtil;
import com.ruoyi.mixun.common.utils.ip.IpUtils;
import com.ruoyi.mixun.common.utils.oss.properties.OssProperties;
import com.ruoyi.mixun.config.log.DingDingLogPushHandler;
import com.ruoyi.mixun.constant.EventTypeEnum;
import com.ruoyi.mixun.constant.UserPunishType;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.dto.TikTokLoginRequest;
import com.ruoyi.mixun.dto.ApiUserInfoDTO;
import com.ruoyi.mixun.dto.UserLoginResultDTO;
import com.ruoyi.mixun.dto.business.UserInfoReply;
import com.ruoyi.mixun.dto.business.UserLoginReply;
import com.ruoyi.mixun.dto.business.UserQrcodeReply;
import com.ruoyi.mixun.dto.business.UserShareStatReply;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.exception.VerificationCodeNotMatchException;
import com.ruoyi.mixun.exception.WxUserApiException;
import com.ruoyi.mixun.security.UserTokenOperator;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.service.business.impl.UserValidator;
import com.ruoyi.mixun.service.kafka.ChannelKafkaSendFacadeService;
import com.ruoyi.mixun.service.wechat.WxLoginService;
import com.ruoyi.mixun.service.wechat.dto.WxUserInfoDTO;
import com.ruoyi.mixun.util.IdGenerator;
import com.ruoyi.mixun.util.baidu.BaiduAuditUtil;
import com.ruoyi.mixun.util.baidu.CheckResult;
import com.ruoyi.mixun.util.jiguang.JiGuangLogin;
import com.ruoyi.mixun.util.jiguang.JiGuangVerifyResult;
import com.ruoyi.mixun.util.sms.SmsService;
import com.ruoyi.mixun.util.tiktok.TikTokService;
import com.ruoyi.mixun.util.tiktok.dto.TikTokSessionKeyDTO;
import com.ruoyi.mixun.util.weixin.WxLoginV2;
import com.ruoyi.mixun.vo.*;
import com.ruoyi.mixun.vo.business.*;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import me.chanjar.weixin.common.bean.WxOAuth2UserInfo;
import me.chanjar.weixin.common.bean.oauth2.WxOAuth2AccessToken;
import me.chanjar.weixin.mp.api.WxMpService;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RLock;
import org.redisson.api.RMapCache;
import org.redisson.api.RSet;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Valid
@Slf4j
@Api(tags = "用户api")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.UserApi")
@RequestMapping("/mixun/api/user")
public class UserApi extends BaseApi {
    @org.springframework.beans.factory.annotation.Value("${mixun.integrations.wechat-enabled:false}")
    private boolean wechatEnabled;
    @org.springframework.beans.factory.annotation.Value("${mixun.integrations.jiguang-login-enabled:false}")
    private boolean jiguangLoginEnabled;
    @org.springframework.beans.factory.annotation.Value("${mixun.external.sms-enabled:false}")
    private boolean smsLoginEnabled;



    @Autowired
    private IUserService userService;
    @Autowired
    private IUserinfoService userinfoService;
    @Autowired
    private IUserinfoRecordService userinfoRecordService;
    @Autowired
    private SmsService smsService;
    @Autowired
    private WxLoginService wxLoginService;
    @Autowired
    private IUserWalletBalanceService userWalletBalanceService;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private UserTokenOperator userTokenOperator;
    @Autowired
    private IUserSpouseConfigService userSpouseConfigService;
    @Autowired
    private IUserLookRecordService userLookRecordService;
    @Autowired
    private OssProperties ossProperties;
    @Autowired(required=false)
    private WxMpService wxMpService;
    @Autowired
    private IQaAnswerSheetService qaAnswerSheetService;
    @Autowired(required=false)
    private IpLocationUtil ipLocationUtil;
    @Autowired
    private IStatDayUserInviteService statDayUserInviteService;
    @Autowired
    private TikTokService tikTokService;
    @Autowired
    private BaiduAuditUtil baiduAuditUtil;
    @Autowired
    private UserPunishService userPunishService;
    @Autowired
    private UserCancelRecordService userCancelRecordService;
    @Autowired
    private UserValidator userValidator;
    @Autowired
    private ChannelKafkaSendFacadeService channelKafkaSendFacadeService;
    @Autowired
    private WxLoginV2 wxLoginV2;
    @Autowired
    private LocalLockTemplate lockTemplate;
    @Autowired
    private DingDingLogPushHandler dingDingLogPushHandler;
    @Autowired
    private JiGuangLogin jiGuangLogin;
    @Autowired
    private IEventTrackLogService eventTrackLogService;
    @Autowired
    private IUserPrivacySettingsService userPrivacySettingsService;
    @Autowired
    private ISingleBottleUserService singleBottleUserService;


    /**
     * 手机登录
     *
     * @param headers
     * @param mobileLoginParam
     * @return
     */
    @ApiOperation("手机号登录")
    @PostMapping("/login")
    public Result<UserLoginResultDTO> loginByMobile(@RequestHeader Map<String, String> headers,
                                                    @RequestBody MobileLoginParam mobileLoginParam) throws Exception {
        if (!smsLoginEnabled) return Result.failure("短信登录暂未启用");
        CommonParam commonParam = getCommonParam(headers);

        String mobile = mobileLoginParam.getMobile();
        String smsCode = mobileLoginParam.getSmsCode();
        Long inviterUid = mobileLoginParam.getInviterUid();
        String registerId = mobileLoginParam.getRegisterId();
        log.info("极光id={}", registerId);

        if (StringUtils.isEmpty(mobile)) {
            return Result.failure("手机号为空");
        }
        if (StringUtils.isEmpty(smsCode)) {
            return Result.failure("验证码为空");
        }
        if (!smsService.check(mobile, smsCode)) {
            throw new VerificationCodeNotMatchException();
        }

        //防止并发登录
        RLock lock = redissonClient.getLock(RedisKeys.R1_WX_LOGIN_LOCK + mobile);

        String nickname = "手机用户";
        String icon = "prod/common/avatar.png";
        Long uid = null;
        int regFlag = 0;
        try {
            if (!lock.tryLock(3L, 5L, TimeUnit.SECONDS)) {
                log.warn("手机登录异常:重复登录 -> mobile:{}", mobile);
                throw new WxUserApiException("重复登录");
            }

            QueryWrapper<User> userQueryWrapper = new QueryWrapper<User>().eq("phone", mobile).eq("status", 2);
            List<User> list = userService.list(userQueryWrapper);
            if (Objects.nonNull(list) && !list.isEmpty()) {
                User user = list.get(0);
                if (Objects.nonNull(user) && Objects.nonNull(user.getUnlockTime())) {
                    if (user.getUnlockTime().after(new Date())){
                        //计算解封天数
                        long days = (user.getUnlockTime().getTime() - System.currentTimeMillis()) / (1000 * 60 * 60 * 24);
                        //计算减去天数剩下小时
                        long hours = (user.getUnlockTime().getTime() - System.currentTimeMillis()) / (1000 * 60 * 60);
                        if (hours > 24){
                            hours = hours % 24;
                        }
                        return Result.failure("账号已锁定，解封天数为：" + days + "天"+ hours + "小时");
                    }else {
                        UpdateWrapper<User> userUpdateWrapper = new UpdateWrapper<User>().eq("uid", user.getUid()).set("unlock_time", null).set("status", 0);
                        userService.update(userUpdateWrapper);
                    }
                }else {
                    return Result.failure("账号已锁定");
                }
            }
            User userDb = userService.selectNormalUserByMobile(mobile);
            if (Objects.nonNull(userDb)) {
                //登录
                //判断用户是否有登录权限，注册、禁登
                userValidator.validateLoginForbidden(userDb.getUid());

                if (Objects.nonNull(registerId)) {
                    QueryWrapper<User> userQueryWrapper1 = new QueryWrapper<User>().eq("register_id", registerId);
                    List<User> list1 = userService.list(userQueryWrapper1);
                    String registerId1 = userDb.getRegisterId();
                    if (Objects.nonNull(list1) && list1.size() > 0) {
                        for (User user : list1) {
                            if (Objects.equals(user.getUid(), userDb.getUid())) {
                                if (StringUtils.isEmpty(registerId1) || !registerId.equals(registerId1)) {
                                    userDb.setRegisterId(registerId);
                                    userService.updateById(userDb);
                                }
                            } else {
                                user.setRegisterId("");
                                userService.updateById(user);
                            }
                        }
                    }else {
                        userDb.setRegisterId(registerId);
                        userService.updateById(userDb);
                    }
                }

                uid = userDb.getUid();
                nickname = userDb.getNickname();
                icon = userDb.getIcon();

//                TODO 登录推送Kafka
                if (Objects.nonNull(commonParam) && commonParam.getPlatType() == 4) {
                    channelKafkaSendFacadeService.sendKafkaChannelUserLogin(uid, commonParam,userDb);
                }
            } else {
//                User user1 = userService.selectByMobile(mobile);
                QueryWrapper<User> userQueryWrapper1 = new QueryWrapper<User>().eq("phone", mobile).orderByDesc("cancel_time").last("limit 1");
                User user1 = userService.getOne(userQueryWrapper1);
                if (Objects.nonNull(user1)) {
                    userValidator.validateRegForbidden(user1.getUid());
                }

                //注册
                regFlag = 1;

                User user = new User();
                user.setNickname(nickname);
                user.setPhone(mobile);
                user.setIcon(icon);
//                生成密询号
                String mixun = IdGenerator.generate("mixun");
                user.setRegisterId(registerId);
                user.setMixunId(mixun);
                user.setShareUid(inviterUid);
                if (Objects.nonNull(commonParam)) user.setCh(commonParam.getCh());
                userService.insert(user);
                uid = user.getUid();
                //初始化用户一些信息
                userService.initUserOtherInfo(uid);
                Userinfo userinfo = new Userinfo();
                userinfo.setUid(uid);
                userinfo.setNickname(nickname);
                userinfo.setIcon(icon);
                userinfo.setPhone(mobile);
                userinfo.setMixunId(mixun);

                String ip = IpUtils.getIpAddr(ServletUtils.getRequest());
                userinfo.setIp(ip);
                userinfo.setIpCity(optionalIpCity(ip, true));
//                userinfo.setIpCity(optionalIpCity(ip, false));
                if (userinfoService.insertUserinfo(userinfo) < 1) {
                    throw new CustomException("初始化用户资料失败");
                }
                //用户隐私设置
                UserPrivacySettings userPrivacySettings = new UserPrivacySettings();
                userPrivacySettings.setUid(uid);
                userPrivacySettingsService.save(userPrivacySettings);

                //钱包积分
                //注销过没
                Boolean hasCanceled = userCancelRecordService.hasCanceled(uid);
//                if(!hasCanceled)userWalletBalanceService.addFreePoints(uid, 20);
                if (Objects.nonNull(inviterUid) && inviterUid != 0) {
                    StatDayUserInvite statDayUserInvite = new StatDayUserInvite();
                    statDayUserInvite.setDate(DateUtil.formatDateToDate(new Date()));
                    statDayUserInvite.setUid(inviterUid);
                    StatDayUserInvite one = statDayUserInviteService.getOne(statDayUserInvite);
                    if (Objects.isNull(one)) {
                        statDayUserInvite = new StatDayUserInvite();
                        statDayUserInvite.setDate(new Date());
                        statDayUserInvite.setUid(inviterUid);
                        statDayUserInvite.setInviteUserSum(1);
                        statDayUserInvite.setCreateAt(new Date());
                        statDayUserInvite.setUpdateAt(new Date());
                        statDayUserInviteService.save(statDayUserInvite);
                    } else {
                        one.setUpdateAt(new Date());
                        one.setInviteUserSum(one.getInviteUserSum() + 1);
                        statDayUserInviteService.updateById(one);
                    }
                }
                if (Objects.nonNull(commonParam) && commonParam.getPlatType() == 4) {
                    ApiUserInfoDTO userInfoDTO = new ApiUserInfoDTO();
                    userInfoDTO.setSex(userinfo.getSex());
                    userInfoDTO.setRegTime(new Date());
                    userInfoDTO.setRtCity(userinfo.getCity());
                    channelKafkaSendFacadeService.sendKafkaChannelUserRegister(uid, commonParam, user, userInfoDTO);
                }
            }
        } catch (Exception e) {
            log.error("调用微信API出现异常", e);
            throw e;
        } finally {
            if (lock.isLocked()) {
                lock.unlock();
            }
        }

        String token = userTokenOperator.addUserToken(uid);

        UserLoginResultDTO userLoginResultDTO = new UserLoginResultDTO();
        userLoginResultDTO.setWxAvatar(icon);
        userLoginResultDTO.setWxNickname(nickname);
        userLoginResultDTO.setToken(token);
        userLoginResultDTO.setRegFlag(regFlag);
        return Result.success(userLoginResultDTO);
    }

    /**
     * 极光登录
     *
     * @param headers
     * @param param
     * @return
     * @throws IOException
     */
    @ApiOperation("极光登录")
    @PostMapping("/jvlogin")
    public Result<UserLoginResultDTO> loginByJiGuang(@RequestHeader Map<String, String> headers,
                                                     @RequestBody JiGuangLoginParam param) throws IOException {
        if (!jiguangLoginEnabled) return Result.failure("极光登录暂未启用");
        if (StringUtils.isEmpty(param.getLoginToken())) {
            return Result.failure("极光认证loginToken为空");
        }
        CommonParam commonParam = getCommonParam(headers);
        validateCh(commonParam);

        String loginToken = param.getLoginToken();

        JiGuangVerifyResult verifyResult = jiGuangLogin.loginTokenVerify(loginToken, "", commonParam);
        if (verifyResult == null) {

            return Result.failure("极光认证返回为null");
        }

        if (!verifyResult.isSuccess()) {

            return Result.failure("极光认证失败: " + verifyResult.getContent());
        }

        UserLoginResultDTO userLoginResultDTO = userService.loginByJiGuang(verifyResult, commonParam, param.getInviterUid());
        String token = userLoginResultDTO.getToken();



        if (StringUtils.isNotEmpty(token)) {
            Long uidBy = userService.getUidByToken(token);
            String registerId = param.getRegisterId();
            User user = userService.getById(uidBy);
            //            TODO 登录成功后，判断用户状态是否被禁用
            Integer status = user.getStatus();
            if (Objects.nonNull(status) && status == 2) {
                return Result.failure("该账号已被禁用！");
            }
            if (Objects.nonNull(status) && status == 1) {
                return Result.failure("该账号已被注销！");
            }


            if (Objects.nonNull(registerId)) {
                QueryWrapper<User> userQueryWrapper1 = new QueryWrapper<User>().eq("register_id", registerId);
                List<User> list1 = userService.list(userQueryWrapper1);
                String registerId1 = user.getRegisterId();
                if (Objects.nonNull(list1) && list1.size() > 0) {
                    for (User userByList : list1) {
                        if (userByList.getUid() == user.getUid()) {
                            if (StringUtils.isEmpty(registerId1) || !registerId.equals(registerId1)) {
                                user.setRegisterId(registerId);
                                userService.updateById(user);
                            }
                        } else {
                            userByList.setRegisterId("");
                            userService.updateById(userByList);
                        }
                    }
                } else {
                    user.setRegisterId(registerId);
                    userService.updateById(user);
                }
            }

            log.info("极光登录成功, uid={}", uidBy);
            QueryWrapper<UserPrivacySettings> settingsQueryWrapper = new QueryWrapper<UserPrivacySettings>().eq("uid", uidBy);
            UserPrivacySettings userPrivacySettings1 = userPrivacySettingsService.getOne(settingsQueryWrapper);
            if (Objects.isNull(userPrivacySettings1)) {
                //用户隐私设置
                UserPrivacySettings userPrivacySettings = new UserPrivacySettings();
                userPrivacySettings.setUid(uidBy);
                userPrivacySettingsService.save(userPrivacySettings);
            }
        }
        return Result.success(userLoginResultDTO);
    }

    @ApiOperation("密询号密码登录")
    @PostMapping("/loginByUserPassword")
    public Result<UserLoginResultDTO> loginByUserPassword(@RequestHeader Map<String, String> headers,
                                                          @RequestBody UserPasswordLoginParam param) throws Exception {
        if(param == null || StringUtils.isBlank(param.getMixunId()) || StringUtils.isBlank(param.getPassword())) return Result.failure("请输入密询号和密码");
        User user = userService.selectNormalUserByPassword(param.getMixunId());
        String hash = user == null ? null : user.getPassword();
        if(hash == null || !hash.startsWith("$2") || !com.ruoyi.common.utils.SecurityUtils.matchesPassword(param.getPassword(),hash)) return Result.failure("账号密码错误，历史无有效密码的账号需先重置密码");
        userValidator.validateLoginForbidden(user.getUid());
        UserLoginResultDTO result = new UserLoginResultDTO();
        result.setToken(userTokenOperator.addUserToken(user.getUid())); result.setWxAvatar(user.getIcon()); result.setWxNickname(user.getNickname()); result.setRegFlag(0);
        return Result.success(result);
    }

    @PostMapping("wxlogin")
    @ApiOperation("小程序微信授权登录接口")
    public Result<UserLoginReply> login(@RequestHeader Map<String, String> headers,
                                        @Valid @RequestBody EnrollRequest.WxLoginRequest wxLoginRequest) throws Exception {
        if (!wechatEnabled) return Result.failure("微信登录暂未启用");
        log.info("小程序微信授权登录接口 wxLoginRequest={}", wxLoginRequest);

        CommonParam commonParam = getCommonParam(headers);
        String code = wxLoginRequest.getCode();
        String encryptedData = wxLoginRequest.getEncryptedData();
        String iv = wxLoginRequest.getIv();
        if (StringUtils.isBlank(code) || StringUtils.isBlank(encryptedData) || StringUtils.isBlank(iv)) {
            return Result.failure("未授权手机实名，无法登录");
        }
        Long shareUid = wxLoginRequest.getShareUid();

        WxUserInfoDTO wxUserInfoDTO = wxLoginService.getUserInfo(code, encryptedData, iv);
        if (!wxUserInfoDTO.getSuccess()) {
            return Result.failure("调用微信登录授权API出现异常:" + wxUserInfoDTO.getErrMsg());
        }
        String openid = wxUserInfoDTO.getOpenId();
        String unionId = wxUserInfoDTO.getUnionId();
        String nickname = wxUserInfoDTO.getNickname();
        String avatarUrl = wxUserInfoDTO.getAvatarUrl();
//        String sex = wxUserInfoDTO.getGender().toString();
        String city = wxUserInfoDTO.getCity();
        String phoneNumber = wxUserInfoDTO.getPhoneNumber();
        String sessionKey = wxUserInfoDTO.getSessionKey();

        //防止并发登录
        RLock lock = redissonClient.getLock(RedisKeys.R1_WX_LOGIN_LOCK + openid);
        // 注册标记
        int regFlag = 0;
        Long uid = null;
        nickname = StringUtils.isBlank(nickname) ? "微信用户" : nickname;
        avatarUrl = StringUtils.isBlank(avatarUrl) ? "prod/common/avatar.png"
                : avatarUrl;
        int status;
        try {
            if (!lock.tryLock(3L, 5L, TimeUnit.SECONDS)) {
                log.warn("微信授权登录异常:重复登录 -> openId:{}", wxUserInfoDTO.getOpenId());
                throw new WxUserApiException("重复登录");
            }
            User userDb = userService.selectByMobileOrOpenid(phoneNumber, null, unionId);
            if (Objects.nonNull(userDb)) {
                uid = userDb.getUid();

                //判断用户是否有登录权限，注册、禁登
                userValidator.validateLoginForbidden(userDb.getUid());

                //登录
                status = userinfoService.selectByUid(uid).getUserStatus();
                if (StringUtils.isBlank(userDb.getOpenidMp())) {
                    userDb.setOpenidMp(openid);
                    userDb.setUnionid(unionId);
                }
                if (StringUtils.isBlank(userDb.getPhone())) {
                    userDb.setPhone(phoneNumber);
                }
                userDb.setSessionKey(sessionKey);
                userService.updateById(userDb);
            } else {
                status = 1;
                regFlag = 1;
                //注册
                User user = new User();
                user.setOpenidMp(openid);
                user.setUnionid(unionId);
                user.setNickname(nickname);
                user.setIcon(avatarUrl);
                user.setShareUid(shareUid);
                user.setPhone(phoneNumber);
                user.setSessionKey(sessionKey);
                if (Objects.nonNull(commonParam)) user.setCh(commonParam.getCh());
                userService.insert(user);
                uid = user.getUid();
                //初始化用户一些信息
                userService.initUserOtherInfo(uid);

                Userinfo userinfo = new Userinfo();
                userinfo.setUid(uid);
                userinfo.setNickname(nickname);
                userinfo.setIcon(avatarUrl);
                userinfo.setPhone(phoneNumber);
//                userinfo.setSex(sex);
                userinfo.setCity(city);
                String ip = IpUtils.getIpAddr(ServletUtils.getRequest());
                userinfo.setIp(ip);
                userinfo.setIpCity(optionalIpCity(ip, false));
                if (userinfoService.insertUserinfo(userinfo) < 1) {
                    throw new CustomException("初始化用户资料失败");
                }
                //钱包积分
                Boolean hasCanceled = userCancelRecordService.hasCanceled(uid);
                if (!hasCanceled) userWalletBalanceService.addFreePoints(uid, 20);

                if (Objects.nonNull(shareUid) && shareUid != 0) {
                    StatDayUserInvite statDayUserInvite = new StatDayUserInvite();
                    statDayUserInvite.setDate(DateUtil.formatDateToDate(new Date()));
                    statDayUserInvite.setUid(shareUid);
                    StatDayUserInvite one = statDayUserInviteService.getOne(statDayUserInvite);
                    if (Objects.isNull(one)) {
                        statDayUserInvite = new StatDayUserInvite();
                        statDayUserInvite.setDate(new Date());
                        statDayUserInvite.setUid(shareUid);
                        statDayUserInvite.setInviteUserSum(1);
                        statDayUserInvite.setCreateAt(new Date());
                        statDayUserInvite.setUpdateAt(new Date());
                        statDayUserInvite.setInviteUserSum(1);
                        statDayUserInviteService.save(statDayUserInvite);
                    } else {
                        one.setUpdateAt(new Date());
                        one.setInviteUserSum(one.getInviteUserSum() + 1);
                        statDayUserInviteService.updateById(one);
                    }
                }
                if (Objects.nonNull(commonParam) && commonParam.getPlatType() == 4) {
                    ApiUserInfoDTO userInfoDTO = new ApiUserInfoDTO();
                    userInfoDTO.setSex(userinfo.getSex());
                    userInfoDTO.setRegTime(new Date());
                    userInfoDTO.setRtCity(userinfo.getCity());
                    channelKafkaSendFacadeService.sendKafkaChannelUserRegister(uid, commonParam, user, userInfoDTO);
                }
            }
        } catch (Exception e) {
            log.error("调用微信API出现异常", e);
            throw e;
        } finally {
            if (lock.isLocked()) {
                lock.unlock();
            }
        }
        String token = userTokenOperator.addUserToken(uid);

        UserLoginReply userLoginReply = new UserLoginReply();
        userLoginReply.setStatus(status);
        userLoginReply.setUid(uid);
        userLoginReply.setToken(token);
        userLoginReply.setRegFlag(regFlag);
        userLoginReply.setNickname(nickname);
        userLoginReply.setAvatar(avatarUrl);
        userLoginReply.setOpenId(openid);
        return Result.success(userLoginReply);
    }


    /**
     * 微信登录
     *
     * @param headers
     * @param wxLoginParam
     * @return
     */
    @ApiOperation("微信登录")
    @PostMapping("/loginByWx")
    public Result<UserLoginResultDTO> loginByWx(@RequestHeader Map<String, String> headers,
                                                @RequestBody WxLoginParam wxLoginParam) {
        if (!wechatEnabled) return Result.failure("微信登录暂未启用");

        CommonParam commonParam = getCommonParam(headers);
        validateCh(commonParam);

        String wxAuthCode = wxLoginParam.getWxAuthCode();
        Long inviterUid = wxLoginParam.getInviterUid();
        if (StringUtils.isEmpty(wxAuthCode)) {
            return Result.failure("微信临时授权码为空，请重试");
        }

        com.ruoyi.mixun.util.weixin.WxLoginResultDTO wxLoginResultDTO = null;
        String lockKey = RedisKeys.WX_LOGIN_LOCK + wxAuthCode;
        //30秒过期，5秒排队
        LockInfo lock = lockTemplate.lock(lockKey, 30000L, 5000L);
        try {
            if (null == lock) {
                log.error("获取微信登录分布式锁失败");
                dingDingLogPushHandler.pushMessage("获取微信登录分布式锁失败");
                return Result.failure("获取微信登录分布式锁失败");
            }
            try {
                wxLoginResultDTO = wxLoginV2.getAccessToken(commonParam, wxAuthCode);
                if (!wxLoginResultDTO.getSuccess()) {
                    RMapCache<String, com.ruoyi.mixun.util.weixin.WxLoginResultDTO> map = redissonClient.getMapCache(RedisKeys.WX_LOGIN_CACHE_MAP);
                    com.ruoyi.mixun.util.weixin.WxLoginResultDTO o = map.get(wxAuthCode);
                    if (o != null) {
                        wxLoginResultDTO = o;
                    } else {
                        log.error("调用微信登录授权API出现异常code: " + wxLoginResultDTO.getErrCode() + ",msg:" + wxLoginResultDTO.getErrMsg());
                dingDingLogPushHandler.pushMessage("调用微信登录授权API失败");
                        return Result.failure("调用微信登录授权API出现异常: " + wxLoginResultDTO.getErrMsg());
                    }
                }
            } catch (IOException e) {
                log.error("微信登录失败", e);
                dingDingLogPushHandler.pushMessage("微信登录失败");
                return Result.failure("微信登录失败");
            }
            RMapCache<String, com.ruoyi.mixun.util.weixin.WxLoginResultDTO> map = redissonClient.getMapCache(RedisKeys.WX_LOGIN_CACHE_MAP);
            map.put(wxAuthCode, wxLoginResultDTO, 60L, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.error("获取微信登录分布式锁出现异常", e);
        } finally {
            lockTemplate.releaseLock(lock);
        }

        UserLoginResultDTO userLoginResultDTO = userService.loginByWx(wxLoginResultDTO, commonParam, inviterUid);
        return Result.success(userLoginResultDTO);
    }


    @ApiOperation("公众号授权登录")
    @PostMapping("/mpLogin")
    public Result<UserLoginReply> mpLogin(@RequestHeader Map<String, String> headers,
                                          @RequestBody WxMpLoginRequest wxMpLoginRequest) throws Exception {
        if (!wechatEnabled || wxMpService == null) return Result.failure("微信公众号登录暂未启用");
        String code = wxMpLoginRequest.getCode();

        CommonParam commonParam = getCommonParam(headers);
        //防止并发登录
        RLock lock = redissonClient.getLock(RedisKeys.R1_WX_LOGIN_LOCK + code);
        Long uid = null;
        String openId;
        int status;//用户信息状态
        String nickname = "微信用户";
        String avatarUrl = "prod/common/avatar.png";
        int regFlag = 0;
        try {
            if (!lock.tryLock(3L, 5L, TimeUnit.SECONDS)) {
                log.warn("微信公众号授权登录异常:重复登录 -> code:{}", code);
                throw new WxUserApiException("重复登录");
            }
            WxOAuth2AccessToken wxMpOAuth2AccessToken = wxMpService.getOAuth2Service().getAccessToken(code);
            openId = wxMpOAuth2AccessToken.getOpenId();
            String unionId = wxMpOAuth2AccessToken.getUnionId();

            WxOAuth2UserInfo userInfo = wxMpService.getOAuth2Service().getUserInfo(wxMpOAuth2AccessToken, null);
            nickname = userInfo.getNickname();
            avatarUrl = userInfo.getHeadImgUrl();
            Integer sex = userInfo.getSex();
            String city = userInfo.getCity();

            User userDb = userService.selectByMobileOrOpenid(null, null, unionId);
            if (Objects.nonNull(userDb)) {
                uid = userDb.getUid();
                //判断用户是否有登录权限，注册、禁登
                userValidator.validateLoginForbidden(userDb.getUid());
                //登录
                if (StringUtils.isBlank(userDb.getOpenid())) {
                    userDb.setOpenid(openId);
                    userDb.setUnionid(unionId);
                }
                if (StringUtils.isBlank(userDb.getNickname())) {
                    userDb.setNickname(nickname);
                }
                if (StringUtils.isBlank(userDb.getIcon())) {
                    userDb.setIcon(avatarUrl);
                }
                userService.updateById(userDb);

                Userinfo userinfo = userinfoService.selectByUid(uid);
                status = userinfo.getUserStatus();
                if (StringUtils.isBlank(userinfo.getNickname())) {
                    userinfo.setNickname(nickname);
                }
                if (StringUtils.isBlank(userinfo.getIcon())) {
                    userinfo.setIcon(avatarUrl);
                }
                if (StringUtils.isBlank(userinfo.getSex())) {
                    userinfo.setSex(sex.toString());
                }
                if (StringUtils.isBlank(userinfo.getCity())) {
                    userinfo.setCity(city);
                }
                userinfoService.updateUserinfo(userinfo);
            } else {
                //注册
                status = 1;
                regFlag = 1;

                User user = new User();
                user.setOpenid(openId);
                user.setUnionid(unionId);
                user.setNickname(nickname);
                user.setIcon(avatarUrl);
                if (Objects.nonNull(commonParam)) user.setCh(commonParam.getCh());
                userService.insert(user);
                uid = user.getUid();
                //初始化用户一些信息
                userService.initUserOtherInfo(uid);

                Userinfo userinfo = new Userinfo();
                userinfo.setUid(uid);
                userinfo.setNickname(nickname);
                userinfo.setIcon(avatarUrl);
                userinfo.setSex(sex.toString());
                userinfo.setCity(city);
                String ip = IpUtils.getIpAddr(ServletUtils.getRequest());
                userinfo.setIp(ip);
                userinfo.setIpCity(optionalIpCity(ip, false));
                if (userinfoService.insertUserinfo(userinfo) < 1) {
                    throw new CustomException("初始化用户资料失败");
                }
                //钱包积分
                Boolean hasCanceled = userCancelRecordService.hasCanceled(uid);
                if (!hasCanceled) userWalletBalanceService.addFreePoints(uid, 20);

                if (Objects.nonNull(commonParam) && commonParam.getPlatType() == 4) {
                    ApiUserInfoDTO userInfoDTO = new ApiUserInfoDTO();
                    userInfoDTO.setSex(userinfo.getSex());
                    userInfoDTO.setRegTime(new Date());
                    userInfoDTO.setRtCity(userinfo.getCity());
                    channelKafkaSendFacadeService.sendKafkaChannelUserRegister(uid, commonParam, user, userInfoDTO);
                }
            }

        } catch (Exception e) {
            log.error("调用微信公众号登录API出现异常", e);
            throw e;
        } finally {
            if (lock.isLocked()) {
                lock.unlock();
            }
        }

        String token = userTokenOperator.addUserToken(uid);
        UserLoginReply userLoginReply = new UserLoginReply();
        userLoginReply.setStatus(status);
        userLoginReply.setUid(uid);
        userLoginReply.setToken(token);
        userLoginReply.setNickname(nickname);
        userLoginReply.setAvatar(avatarUrl);
        userLoginReply.setOpenId(openId);
        userLoginReply.setRegFlag(regFlag);
        return Result.success(userLoginReply);
    }


    @ApiOperation("抖音小程序授权登录接口")
    @PostMapping("/tiktokLogin")
    public Result<UserLoginReply> loginByTikTok(@RequestHeader Map<String, String> headers,
                                                @Valid @RequestBody TikTokLoginRequest req) throws InterruptedException {
        String code = req.getCode();
        if (StringUtils.isEmpty(code)) {
            return Result.failure("抖音登录授权码为空");
        }
        CommonParam commonParam = getCommonParam(headers);
        commonParam.setShareUid(req.getShareUid());

        UserLoginReply userLoginReply = null;
        RLock lock = redissonClient.getLock(RedisKeys.R1_TIKTOK_LOGIN_LOCK + code);
        try {
            if (!lock.tryLock(3L, 5L, TimeUnit.SECONDS)) {
                log.warn("抖音登录授权登录异常, code:{}", code);
                return Result.failure("重复登录");
            }

            TikTokSessionKeyDTO ttSessionKeyDTO = tikTokService.getSessionKey(code, commonParam.getMiniAppId());
            if (!ttSessionKeyDTO.getSuccess()) {
                return Result.failure("调用抖音登录授权API出现异常:" + ttSessionKeyDTO.getErrTips());
            }
            userLoginReply = userService.loginByTikTok(ttSessionKeyDTO, commonParam);

        } catch (ServiceException e) {
            log.warn("抖音登录异常,  code={}", code);
            return Result.failure(e.getMessage());
        } catch (Exception e) {
            log.error("抖音登录异常，获取分布式锁出现异常, code={}", code);
            throw e;
//            return Result.failure("抖音登录异常");
        } finally {
            if (lock.isLocked()) {
                lock.unlock();
            }
        }
        log.info("linkIdInfo[login]->uid:{}, commonParam:{}", userLoginReply.getUid(), commonParam);
        return Result.success(userLoginReply);
    }


    @PostMapping("/wxUserInfo/modify")
    @ApiOperation("微信用户信息初始化")
    public Result<Void> wxUserInfoModify(@Valid @RequestBody EnrollRequest.WxLoginRequest wxLoginRequest,
                                         @RequestHeader Map<String, String> headers) throws Exception {
        if (!wechatEnabled) return Result.failure("微信用户信息能力暂未启用");
        log.info("微信用户信息初始化 wxLoginRequest={}", wxLoginRequest);
        Long uidBy = userTokenOperator.getUidByToken(getToken(headers));
        String encryptedData = wxLoginRequest.getEncryptedData();
        String iv = wxLoginRequest.getIv();
        String rawData = wxLoginRequest.getRawData();
        String signature = wxLoginRequest.getSignature();

        User user = userService.getById(uidBy);
        String sessionKey = user.getSessionKey();
        WxUserInfoDTO wxUserInfoDTO = wxLoginService.decodeWxUserInfo(sessionKey, encryptedData, iv);

        user.setNickname(wxUserInfoDTO.getNickname());
        user.setIcon(wxUserInfoDTO.getAvatarUrl());
        userService.updateById(user);

        Userinfo userinfo = new Userinfo();
        userinfo.setUid(uidBy);
        userinfo.setNickname(wxUserInfoDTO.getNickname());
        userinfo.setIcon(wxUserInfoDTO.getAvatarUrl());
        userinfo.setCity(wxUserInfoDTO.getCity());
        userinfo.setSex(wxUserInfoDTO.getGender().toString());
        userinfoService.updateUserinfoByUid(userinfo);
        return Result.success();

    }

    @PostMapping("getUserMobile")
    @ApiOperation("获取微信手机号")
    public Result<User> getUserMobile(@Valid @RequestBody UserMobileRequest userMobileRequest) throws Exception {
        if (!wechatEnabled) return Result.failure("微信手机号能力暂未启用");

        Long uid = userMobileRequest.getUid();
        String code = userMobileRequest.getCode();

        String userMobile = wxLoginService.getUserMobile(code);

        User user = new User();
        user.setUid(uid);
        user.setPhone(userMobile);
        userService.updateById(user);
        return Result.success(user);
    }


    @ApiOperation("我的用户信息")
    @PostMapping("/info/me")
    public Result<UserInfoReply> getInfo(@RequestHeader Map<String, String> headers) {

        String token = getToken(headers);
        Long uid = userTokenOperator.getUidByToken(token);
        if (uid == null) {
            return Result.failure("用户不存在");
        }
        User user = userService.getById(uid);
        Userinfo userinfo = userinfoService.selectByUid(uid);
        if (user == null || userinfo == null) return Result.failure("用户资料不存在");
        UserWalletBalance userWalletBalance = userWalletBalanceService.getUserWallet(uid);
        UserInfoReply userInfoReply = new UserInfoReply();
        userinfo.setIcon(displayIcon(userinfo.getIcon()));
        userInfoReply.setUser(user);
        userInfoReply.setUserinfo(userinfo);
        userInfoReply.setUserWalletBalance(userWalletBalance);
        return Result.success(userInfoReply);
    }


    @ApiOperation("脱单瓶用户信息")
    @PostMapping("/info/bySingleUser")
    public Result<UserInfoReply> bySingleUser(@RequestHeader Map<String, String> headers) {

        String token = getToken(headers);
        Long uid = userTokenOperator.getUidByToken(token);
        if (uid == null) {
            return Result.failure("用户不存在");
        }
        User user = userService.getById(uid);

        SingleBottleUser singleBottleUser = singleBottleUserService.selectByUid(uid);
        if (user == null || singleBottleUser == null) return Result.failure("用户资料不存在");
        UserWalletBalance userWalletBalance = userWalletBalanceService.getUserWallet(uid);
        UserInfoReply userInfoReply = new UserInfoReply();
        singleBottleUser.setIcon(displayIcon(singleBottleUser.getIcon()));
        userInfoReply.setUser(user);
        Userinfo userinfo = new Userinfo();
        BeanUtil.copyProperties(singleBottleUser, userinfo);
        userInfoReply.setUserinfo(userinfo);
        userInfoReply.setUserWalletBalance(userWalletBalance);
        return Result.success(userInfoReply);
    }

    @ApiOperation("我的用户信息-查会员")
    @PostMapping("/info/memberLevel")
    public Result<Userinfo> memberLevel(@RequestHeader Map<String, String> headers) {
        String token = getToken(headers);
        Long uid = userTokenOperator.getUidByToken(token);

        Userinfo userinfo = userinfoService.selectByUid(uid);
        return Result.success(userinfo);
    }

    @ApiOperation("别人用户信息")
    @PostMapping("/info/other")
    public Result<UserInfoReply> getOtherUserInfo(@RequestHeader Map<String, String> headers,
                                                  @Valid @RequestBody UserInfoRequest userInfoRequest) {
        Long uidBy = userTokenOperator.getUidByToken(getToken(headers));
        Long targetUid = userInfoRequest.getUid();

        //购买了才能获取
        UserLookRecord userLookRecord = new UserLookRecord();
        userLookRecord.setUid(uidBy);
        userLookRecord.setTargetUid(targetUid);
        List<UserLookRecord> userLookRecords = userLookRecordService.selectUserLookRecordList(userLookRecord);
        if (CollUtil.isEmpty(userLookRecords)) {
            return Result.failure("无权限查看");
        }
        Userinfo userinfo = userinfoService.selectByUid(targetUid);
        UserInfoReply userInfoReply = new UserInfoReply();
        if (!userinfo.getIcon().startsWith("http"))
            userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
        userInfoReply.setUserinfo(userinfo);
        return Result.success(userInfoReply);
    }

    /**
     * 修改用户信息
     *
     * @param headers
     * @param modifyUserInfoParam
     * @return
     */
    @ApiOperation("修改个人信息/资料状态")
    @PostMapping("/info/modify")
    public Result<Void> modifyUserInfo(@RequestHeader Map<String, String> headers,
                                       @Valid @RequestBody ModifyUserInfoParam modifyUserInfoParam) {

        Long uid = userService.getUidByToken(getToken(headers));
        String nickname = modifyUserInfoParam.getNickname();
        String avatarUrl = modifyUserInfoParam.getAvatarUrl();
        String smsCode = modifyUserInfoParam.getSmsCode();
        String phone = modifyUserInfoParam.getPhone();
        String contactQrcode = modifyUserInfoParam.getContactQrcode();
        Userinfo userinfo = userinfoService.selectByUid(uid);

        //是否被处罚
        UserPunish userPunish = new UserPunish();
        userPunish.setUid(uid);
        userPunish.setMobile(phone);
        userPunish.setEndTime(new Date());
        userPunish.setType(UserPunishType.PUBLISH_INFO);
        UserPunish recordByEntity = userPunishService.getRecordByEntity(userPunish);
        if (Objects.nonNull(recordByEntity)) {
            return Result.failure("违规使用，您的账号被限制发布信息，至" +
                    DateUtil.formatDateTime(recordByEntity.getEndTime()) + "恢复");
        }

        if (StringUtils.isNotBlank(modifyUserInfoParam.getAboutMe())) {
            CheckResult checkResult = baiduAuditUtil.textCheck(modifyUserInfoParam.getAboutMe());
            if (!checkResult.getIsPass()) {
                return Result.failure(checkResult.getMsg());
            }
        }
        //修改手机 或 发布修改信息 需要验证码
        Boolean boo = false;
        if (modifyUserInfoParam.getIsPublish()) {
            if (StringUtils.isBlank(smsCode)) {
                //新发布
                return Result.failure("短信验证码不能为空");
            } else {
                if (!smsService.check(phone, smsCode)) {
                    throw new VerificationCodeNotMatchException();
                }
                boo = true;
            }
        }
        if (StringUtils.isNotBlank(phone) && !boo) {
//            Userinfo userinfo = userinfoService.selectByUid(uid);
//            if (!phone.equals(userinfo.getPhone())) {
                if (Objects.isNull(smsCode)) {
                    return Result.failure("短信验证码为空");
                } else {
                    if (!smsService.check(phone, smsCode)) {
                        throw new VerificationCodeNotMatchException();
                    }
                }
//            }
        }
        if (StringUtils.isNotBlank(avatarUrl)) {
            avatarUrl = avatarUrl.replaceAll(ossProperties.getImgDomain(), "");
        }
        if (StringUtils.isNotBlank(contactQrcode)) {
            contactQrcode = contactQrcode.replaceAll(ossProperties.getImgDomain(), "");
        }
        SingleBottleUser singleBottleUser = new SingleBottleUser();
        BeanUtils.copyProperties(modifyUserInfoParam, singleBottleUser);
        singleBottleUser.setUid(uid);
        singleBottleUser.setNickname(userinfo.getNickname());
        singleBottleUser.setIcon(userinfo.getIcon());
        singleBottleUser.setContactQrcode(contactQrcode);

        QueryWrapper<SingleBottleUser> singleBottleUserQueryWrapper = new QueryWrapper<SingleBottleUser>().eq("uid", uid);
        SingleBottleUser one = singleBottleUserService.getOne(singleBottleUserQueryWrapper);
        if(Objects.isNull(one)){
            singleBottleUserService.save(singleBottleUser);
        }else {
            singleBottleUserService.updateUserinfoByUid(singleBottleUser);
        }

        //用户信息修改记录
        UserinfoRecord userinfoRecord = new UserinfoRecord();
        BeanUtils.copyProperties(modifyUserInfoParam, userinfoRecord);
        userinfoRecord.setUid(uid);
        userinfoRecord.setNickname(nickname);
        userinfoRecord.setIcon(avatarUrl);
        userinfoRecord.setContactQrcode(contactQrcode);
        userinfoRecord.setCreateTime(new Date());
        userinfoRecord.setUpdateTime(new Date());
        userinfoRecordService.insertUserinfo(userinfoRecord);

        return Result.success();
    }


    /**
     * 修改用户信息
     *
     * @param headers
     * @param modifyUserInfoParam
     * @return
     */
    @ApiOperation("密询修改个人信息")
    @PostMapping("/info/modifyByMixun")
    public Result<Void> modifyByMixun(@RequestHeader Map<String, String> headers,
                                       @Valid @RequestBody ModifyUserInfoParam modifyUserInfoParam) {


        Long uid = userService.getUidByToken(getToken(headers));
        String nickname = modifyUserInfoParam.getNickname();
        String avatarUrl = modifyUserInfoParam.getAvatarUrl();
        String smsCode = modifyUserInfoParam.getSmsCode();
        String phone = modifyUserInfoParam.getPhone();
        String contactQrcode = modifyUserInfoParam.getContactQrcode();

        //是否被处罚
        UserPunish userPunish = new UserPunish();
        userPunish.setUid(uid);
        userPunish.setMobile(phone);
        userPunish.setEndTime(new Date());
        userPunish.setType(UserPunishType.PUBLISH_INFO);
        UserPunish recordByEntity = userPunishService.getRecordByEntity(userPunish);
        if (Objects.nonNull(recordByEntity)) {
            return Result.failure("违规使用，您的账号被限制发布信息，至" +
                    DateUtil.formatDateTime(recordByEntity.getEndTime()) + "恢复");
        }

        if (StringUtils.isNotBlank(modifyUserInfoParam.getAboutMe())) {
            CheckResult checkResult = baiduAuditUtil.textCheck(modifyUserInfoParam.getAboutMe());
            if (!checkResult.getIsPass()) {
                return Result.failure(checkResult.getMsg());
            }
        }
        //修改手机 或 发布修改信息 需要验证码
        Boolean boo = false;
        if (modifyUserInfoParam.getIsPublish()) {
            if (StringUtils.isBlank(smsCode)) {
                //新发布
                return Result.failure("短信验证码不能为空");
            } else {
                if (!smsService.check(phone, smsCode)) {
                    throw new VerificationCodeNotMatchException();
                }
                boo = true;
            }
        }
        if (StringUtils.isNotBlank(phone) && !boo) {
            Userinfo userinfo = userinfoService.selectByUid(uid);
            if (!phone.equals(userinfo.getPhone())) {
                if (Objects.isNull(smsCode)) {
                    return Result.failure("短信验证码为空");
                } else {
                    if (!smsService.check(phone, smsCode)) {
                        throw new VerificationCodeNotMatchException();
                    }
                }
            }
        }
        if (StringUtils.isNotBlank(avatarUrl)) {
            avatarUrl = avatarUrl.replaceAll(ossProperties.getImgDomain(), "");
        }

        LambdaUpdateWrapper<SingleBottleUser> singleBottleUserLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        singleBottleUserLambdaUpdateWrapper.eq(SingleBottleUser::getUid, uid);
        singleBottleUserLambdaUpdateWrapper.set(StringUtils.isNotBlank(nickname), SingleBottleUser::getNickname, nickname);
        singleBottleUserLambdaUpdateWrapper.set(StringUtils.isNotBlank(avatarUrl), SingleBottleUser::getIcon, avatarUrl);
        singleBottleUserService.update(singleBottleUserLambdaUpdateWrapper);

        if (StringUtils.isNotBlank(contactQrcode)) {
            contactQrcode = contactQrcode.replaceAll(ossProperties.getImgDomain(), "");
        }
        Userinfo userinfo = new Userinfo();
        BeanUtils.copyProperties(modifyUserInfoParam, userinfo);
        userinfo.setUid(uid);
        userinfo.setNickname(nickname);
        userinfo.setIcon(avatarUrl);
        userinfo.setContactQrcode(contactQrcode);
        userinfoService.updateUserinfoByUid(userinfo);
        //用户信息修改记录
        UserinfoRecord userinfoRecord = new UserinfoRecord();
        BeanUtils.copyProperties(modifyUserInfoParam, userinfoRecord);
        userinfoRecord.setUid(uid);
        userinfoRecord.setNickname(nickname);
        userinfoRecord.setIcon(avatarUrl);
        userinfoRecord.setContactQrcode(contactQrcode);
        userinfoRecord.setCreateTime(new Date());
        userinfoRecord.setUpdateTime(new Date());
        userinfoRecordService.insertUserinfo(userinfoRecord);

        return Result.success();
    }



    @ApiOperation("搜索用户(高级搜索一个用户)")
    @PostMapping("/info/search")
    public Result<Userinfo> searchUserInfo(@RequestHeader Map<String, String> headers,
                                           @RequestBody UserInfoSearchParam userInfoSearchParam) {

        CommonParam commonParam = getCommonParam(headers);

        Long uidBy = userService.getUidByToken(getToken(headers));
        Userinfo userinfo = new Userinfo();
        BeanUtils.copyProperties(userInfoSearchParam, userinfo);
        userinfo.setUid(uidBy);
        List<Long> excludeUidList = Lists.newArrayList();

        //排除已经购买过的
        UserLookRecord userLookRecord = new UserLookRecord();
        userLookRecord.setUid(uidBy);
        List<UserLookRecord> userLookRecords = userLookRecordService.selectUserLookRecordList(userLookRecord);
        if (CollUtil.isNotEmpty(userLookRecords)) {
            excludeUidList = userLookRecords.stream().map(UserLookRecord::getTargetUid).collect(Collectors.toList());
        }
        //排除答过提的用户
        LambdaQueryWrapper<QaAnswerSheet> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(QaAnswerSheet::getUid, uidBy);
        queryWrapper.eq(QaAnswerSheet::getStatus, 0);
        List<QaAnswerSheet> list = qaAnswerSheetService.list(queryWrapper);
        if (CollUtil.isNotEmpty(list)) {
            excludeUidList.addAll(list.stream().map(QaAnswerSheet::getTargetUid).collect(Collectors.toList()));
        }
        Userinfo userinfoResult = userinfoService.searchRandomOneUser(userinfo, excludeUidList);
        //对数据加密
        userinfoResult.setCity("xxx");
        userinfoResult.setAge("xxx");
        userinfoResult.setConstellation("xxx");
        userinfoResult.setHeight("xxx");
        userinfoResult.setZodiac("xxx");
        userinfoResult.setFaceScore("xxx");
        userinfoResult.setPhone("xxx");
        if (Objects.nonNull(userinfoResult.getIcon())){
            if (!userinfoResult.getIcon().startsWith("http"))
                userinfoResult.setIcon(ossProperties.getImgDomain() + userinfoResult.getIcon());
        }

        if (Objects.nonNull(commonParam)) {
            eventTrackLogService.insert(uidBy, "user_search", EventTypeEnum.advanced_search_key, commonParam);
        }
        return Result.success(userinfoResult);
    }


    @ApiOperation("搜索用户列表(高级搜索)")
    @PostMapping("/info/searchUserList")
    public Result<List<Userinfo>> searchUserList(@RequestHeader Map<String, String> headers,
                                                 @RequestBody UserInfoSearchParam userInfoSearchParam) {

        CommonParam commonParam = getCommonParam(headers);

        Long uidBy = userService.getUidByToken(getToken(headers));
        SingleBottleUser singleBottleUserDb = singleBottleUserService.selectByUid(uidBy);
        if (Objects.isNull(singleBottleUserDb)){
            return Result.failure("请先点击发布信息，填写资料！");
        }

        SingleBottleUser singleBottleUser = new SingleBottleUser();
        BeanUtils.copyProperties(userInfoSearchParam, singleBottleUser);
        singleBottleUser.setUid(uidBy);
        List<Long> excludeUidList = Lists.newArrayList();

        //排除已经购买过的
        UserLookRecord userLookRecord = new UserLookRecord();
        userLookRecord.setUid(uidBy);
        List<UserLookRecord> userLookRecords = userLookRecordService.selectUserLookRecordList(userLookRecord);
        if (CollUtil.isNotEmpty(userLookRecords)) {
            excludeUidList = userLookRecords.stream().map(UserLookRecord::getTargetUid).collect(Collectors.toList());
        }
        //排除答过提的用户
        LambdaQueryWrapper<QaAnswerSheet> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(QaAnswerSheet::getUid, uidBy);
        queryWrapper.eq(QaAnswerSheet::getStatus, 0);
        List<QaAnswerSheet> list = qaAnswerSheetService.list(queryWrapper);
        if (CollUtil.isNotEmpty(list)) {
            excludeUidList.addAll(list.stream().map(QaAnswerSheet::getTargetUid).collect(Collectors.toList()));
        }
        List<SingleBottleUser> userinfos = singleBottleUserService.searchUserList(singleBottleUser, excludeUidList);
        for (SingleBottleUser userinfoResult : userinfos) {
            //对数据加密
            userinfoResult.setCity("xxx");
//            userinfoResult.setAge("xxx");
//            userinfoResult.setConstellation("xxx");
            userinfoResult.setHeight("xxx");
            userinfoResult.setZodiac("xxx");
            userinfoResult.setFaceScore("xxx");
            userinfoResult.setPhone("xxx");
            if (Objects.nonNull(userinfoResult.getIcon())){
                if (!userinfoResult.getIcon().startsWith("http"))
                    userinfoResult.setIcon(ossProperties.getImgDomain() + userinfoResult.getIcon());
            }
        }
        //复制结果到List<Userinfo> userinfos1
        List<Userinfo> userinfos1 = userinfos.stream().map(SingleBottleUser -> {
            Userinfo userinfo1 = new Userinfo();
            BeanUtils.copyProperties(SingleBottleUser, userinfo1);
            return userinfo1;
        }).collect(Collectors.toList());

        if (Objects.nonNull(commonParam)) {
            eventTrackLogService.insert(uidBy, "user_search", EventTypeEnum.advanced_search_key, commonParam);
        }
        return Result.success(userinfos1);
    }


    @ApiOperation("首页推荐用户(缘分交友)")
    @PostMapping("/recommend")
    public Result<Userinfo> recommendUser(@RequestHeader Map<String, String> headers) {
        CommonParam commonParam = getCommonParam(headers);

        Long uidBy = userService.getUidByToken(getToken(headers));
        Userinfo userinfo = new Userinfo();
        userinfo.setUid(uidBy);
        //排除已经购买过的
        List<Long> excludeUidList = Lists.newArrayList();

        //排除已经购买过的
        UserLookRecord userLookRecord = new UserLookRecord();
        userLookRecord.setUid(uidBy);
        List<UserLookRecord> userLookRecords = userLookRecordService.selectUserLookRecordList(userLookRecord);
        if (CollUtil.isNotEmpty(userLookRecords)) {
            excludeUidList = userLookRecords.stream().map(UserLookRecord::getTargetUid).collect(Collectors.toList());
        }
        //排除答过提的用户
        LambdaQueryWrapper<QaAnswerSheet> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(QaAnswerSheet::getUid, uidBy);
        queryWrapper.eq(QaAnswerSheet::getStatus, 0);
        List<QaAnswerSheet> list = qaAnswerSheetService.list(queryWrapper);
        if (CollUtil.isNotEmpty(list)) {
            excludeUidList.addAll(list.stream().map(QaAnswerSheet::getTargetUid).collect(Collectors.toList()));
        }

        Userinfo userinfoResult = userinfoService.searchRandomOneUser(userinfo, excludeUidList);
        //对数据加密
        userinfoResult.setCity("xxx");
        userinfoResult.setAge("xxx");
        userinfoResult.setConstellation("xxx");
        userinfoResult.setHeight("xxx");
        userinfoResult.setZodiac("xxx");
        userinfoResult.setFaceScore("xxx");
        userinfoResult.setPhone("xxx");
        if (Objects.nonNull(userinfoResult.getIcon())){
            if (!userinfoResult.getIcon().startsWith("http"))
                userinfoResult.setIcon(ossProperties.getImgDomain() + userinfoResult.getIcon());
        }

        if (Objects.nonNull(commonParam)) {
            eventTrackLogService.insert(uidBy, "recommend", EventTypeEnum.random_recommend, commonParam);
        }
        return Result.success(userinfoResult);
    }


    @ApiOperation("首页推荐用户列表")
    @PostMapping("/recommendUserList")
    public Result<List<Userinfo>> recommendUserList(@RequestHeader Map<String, String> headers) {
        CommonParam commonParam = getCommonParam(headers);

        Long uidBy = userService.getUidByToken(getToken(headers));

        SingleBottleUser singleBottleUser = new SingleBottleUser();
        singleBottleUser.setUid(uidBy);
        //排除已经购买过的
        List<Long> excludeUidList = Lists.newArrayList();

        //排除已经购买过的
        UserLookRecord userLookRecord = new UserLookRecord();
        userLookRecord.setUid(uidBy);
        List<UserLookRecord> userLookRecords = userLookRecordService.selectUserLookRecordList(userLookRecord);
        if (CollUtil.isNotEmpty(userLookRecords)) {
            excludeUidList = userLookRecords.stream().map(UserLookRecord::getTargetUid).collect(Collectors.toList());
        }
        //排除答过提的用户
        LambdaQueryWrapper<QaAnswerSheet> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(QaAnswerSheet::getUid, uidBy);
        queryWrapper.eq(QaAnswerSheet::getStatus, 0);
        List<QaAnswerSheet> list = qaAnswerSheetService.list(queryWrapper);
        if (CollUtil.isNotEmpty(list)) {
            excludeUidList.addAll(list.stream().map(QaAnswerSheet::getTargetUid).collect(Collectors.toList()));
        }

        List<SingleBottleUser> userinfos = singleBottleUserService.searchUserList(singleBottleUser, excludeUidList);
        for (SingleBottleUser userinfoResult : userinfos) {
            //对数据加密
            userinfoResult.setCity("xxx");
//            userinfoResult.setAge("xxx");
//            userinfoResult.setConstellation("xxx");
            userinfoResult.setHeight("xxx");
            userinfoResult.setZodiac("xxx");
            userinfoResult.setFaceScore("xxx");
            userinfoResult.setPhone("xxx");
            if (Objects.nonNull(userinfoResult.getIcon())){
                if (!userinfoResult.getIcon().startsWith("http"))
                    userinfoResult.setIcon(ossProperties.getImgDomain() + userinfoResult.getIcon());
            }
        }

        //复制结果到List<Userinfo> userinfos1
        List<Userinfo> userinfos1 = userinfos.stream().map(SingleBottleUser -> {
            Userinfo userinfo1 = new Userinfo();
            BeanUtils.copyProperties(SingleBottleUser, userinfo1);
            return userinfo1;
        }).collect(Collectors.toList());

        eventTrackLogService.insert(uidBy, "recommend", EventTypeEnum.random_recommend, commonParam);
        return Result.success(userinfos1);
    }


    @ApiOperation("择偶条件配置")
    @PostMapping("/spouseConfig")
    public Result<Void> spouseConfig(@RequestHeader Map<String, String> headers,
                                     @RequestBody UserSpouseConfigParam userSpouseConfigParam) {

        Long uid = userService.getUidByToken(getToken(headers));
        UserSpouseConfig userSpouseConfig = new UserSpouseConfig();
        BeanUtils.copyProperties(userSpouseConfigParam, userSpouseConfig);
        userSpouseConfig.setUid(uid);

        UserSpouseConfig userSpouseConfigDb = userSpouseConfigService.getByUid(uid);
        if (Objects.isNull(userSpouseConfigDb)) {
            userSpouseConfigService.insertUserSpouseConfig(userSpouseConfig);
        } else {
            userSpouseConfigService.updateByUid(userSpouseConfig);
        }
        return Result.success();
    }


    @ApiOperation("我的择偶条件配置")
    @PostMapping("/getSpouseConfig")
    public Result<UserSpouseConfig> getSpouseConfig(@RequestHeader Map<String, String> headers) {
        Long uid = userService.getUidByToken(getToken(headers));
        return Result.success(userSpouseConfigService.getByUid(uid));
    }


    @ApiOperation("别人的择偶条件")
    @PostMapping("/getSpouseConfig/other")
    public Result<UserSpouseConfig> getSpouseConfigOther(@RequestHeader Map<String, String> headers,
                                                         @Valid @RequestBody UidParam uidParam) {
        return Result.success(userSpouseConfigService.getByUid(uidParam.getUid()));
    }


    @ApiOperation("分享统计")
    @PostMapping("/shareStat")
    public Result<UserShareStatReply> shareStat(@RequestHeader Map<String, String> headers) {
        Long uid = userService.getUidByToken(getToken(headers));
        LambdaQueryWrapper<User> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(User::getShareUid, uid);
        List<User> list = userService.list(queryWrapper);
        UserShareStatReply userShareStatReply = new UserShareStatReply();
        userShareStatReply.setShareUserCount(list.size());

        UserWalletBalance userWalletForceMaster = userWalletBalanceService.getUserWalletForceMaster(uid);
        userShareStatReply.setRevenuePoints(userWalletForceMaster.getRevenuePoints());
        return Result.success(userShareStatReply);
    }


    @ApiOperation("我的邀请二维码")
    @PostMapping("/inviteQrCode")
    public Result<UserQrcodeReply> myQrCode(@RequestHeader Map<String, String> headers) {
//
        Long uid = userService.getUidByToken(getToken(headers));
        Userinfo userinfo = userinfoService.selectByUid(uid);
//        有二维码路径直接返回
        UserQrcodeReply userQrcodeReply = new UserQrcodeReply();
        if (StringUtils.isNotBlank(userinfo.getQrcode())) {
            userQrcodeReply.setQrcode(userinfo.getQrcode());
            return Result.success(userQrcodeReply);
        }
        String userQrcode = wxLoginService.getUserQrcode(uid);
        userinfo.setQrcode(userQrcode);
        userinfoService.updateUserinfo(userinfo);

        userQrcodeReply.setQrcode(userQrcode);
        return Result.success(userQrcodeReply);
    }


    @ApiOperation("每日邀请统计")
    @PostMapping("/statDayUserInvite")
    public Result<List<StatDayUserInvite>> statDayUserInvite(@RequestHeader Map<String, String> headers) {
        Long uid = userService.getUidByToken(getToken(headers));
        StatDayUserInvite statDayUserInvite = new StatDayUserInvite();
        statDayUserInvite.setUid(uid);
        return Result.success(statDayUserInviteService.getList(statDayUserInvite));
    }


    /**
     * 登出
     *
     * @param headers
     * @return
     */
    @ApiOperation("登出")
    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader Map<String, String> headers) {
        String token = getToken(headers);
        userService.logout(token);
        return Result.success();
    }


    /**
     * 注销
     *
     * @param headers
     * @return
     */
    @ApiOperation("注销账号")
    @PostMapping("/account/cancel")
    public Result<Void> cancelAccount(@RequestHeader Map<String, String> headers) {
        Long uid = userService.getUidByToken(getToken(headers));
        Boolean result = userCancelRecordService.submit(uid);
        if (result == null || !result) {
            return Result.failure("提现注销申请失败");
        }
        return Result.success();
    }

    @ApiOperation("注销账号-撤销")
    @PostMapping("/account/cancel/revoke")
    public Result<Void> revokeCancelAccount(@RequestHeader Map<String, String> headers) {
        Long uid = userService.getUidByToken(getToken(headers));
        Boolean result = userCancelRecordService.cancel(uid);
        if (result == null || !result) {
            return Result.failure("取消注销申请失败");
        }
        return Result.success();
    }


    @ApiOperation("是否有待审核的注销记录")
    @PostMapping("/account/cancel/pending")
    public Result<Boolean> hasPendingCancelAccount(@RequestHeader Map<String, String> headers) {
        Long uid = userService.getUidByToken(getToken(headers));
        Boolean result = userCancelRecordService.hasPendingRecord(uid);
        if (result == null) {
            return Result.failure("获取待审核记录失败");
        }
        return Result.success(result);
    }


    private void validateCh(CommonParam commonParam) {
        if (StringUtils.contains(commonParam.getCh(), "debug")) {
            throw new CustomException("您当前的软件运行环境存在风险");
        }
    }


    @ApiOperation("查看用户每天活跃")
    @PostMapping("/dailyActiveUsers")
    public Result<Integer> calculateDailyActiveUsers(@RequestParam("date") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
        // 根据日期构建Redis的键名
        String todayKey = RedisKeys.ACTIVE_EVERY_DAY + date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        // 获取RSet实例并计算大小
        RSet<String> set = redissonClient.getSet(todayKey);
        log.info("今天活跃的用户有，calculateDailyActiveUsers ={}", set);

        return Result.success(set.size());
    }

    @ApiOperation("设置密询号")
    @PostMapping("/setMixunNumber")
    public Result<Void> setMixunNumber(@RequestHeader Map<String, String> headers, @RequestBody UserMixunNumberParam param) {
        Long uid = userService.getUidByToken(getToken(headers));

        User user = userService.getById(uid);
        Userinfo userinfo = userinfoService.selectByUid(uid);
        String mixunId = param.getMixunId();

        String regex = "^[a-zA-Z0-9_-]{6,20}$";
        Pattern pattern1 = Pattern.compile(regex);
        if (StringUtils.isBlank(mixunId) || !pattern1.matcher(mixunId).matches()) {
            return Result.failure("密询号格式不符合！");
        }

        // 检查是否存在5个连续相同的字符或数字
        Pattern pattern = Pattern.compile("(.)\\1{4,}");
        Matcher matcher = pattern.matcher(mixunId);

        if (matcher.find()) {
            return Result.failure("该密询号已存在！");
        } else {
            // 情况2: 字符排重后数量不超过3个
            Set<Character> uniqueChars = new HashSet<>();
            for (char c : mixunId.toCharArray()) {
                uniqueChars.add(c);
            }
            if (uniqueChars.size() <= 3) {
                return Result.failure("该密询号已存在！");
            }

        }

        if (Objects.nonNull(userinfo)) {
            // 判断是否在365天内修改过密询号
            Date mixunTime = user.getMixunTime();
            if (Objects.nonNull(mixunTime)) {
                LocalDate now = LocalDate.now();
                LocalDate localDate = mixunTime.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
                int dayDiff = DateUtil.dayDiff(now, localDate);
                if (dayDiff <= 365) {
                    return Result.failure("一年内不能重复修改密询号!");
                } else {
                    userinfo.setMixunId(mixunId);
                    userinfo.setUpdateTime(new Date());
                    userinfoService.updateById(userinfo);

                    user.setMixunId(mixunId);
                    user.setMixunTime(new Date());
                    userService.updateById(user);
                }
            } else {
                userinfo.setMixunId(mixunId);
                userinfo.setUpdateTime(new Date());
                userinfoService.updateById(userinfo);

                user.setMixunId(mixunId);
                user.setMixunTime(new Date());
                userService.updateById(user);

            }
        }
        return Result.success();
    }

    @ApiOperation("手机换绑")
    @PostMapping("/phoneReplacement")
    public Result<Void> phoneReplacement(@RequestHeader Map<String, String> headers, @RequestBody @Valid PhoneReplacementParam param) {
        log.info("UserApi.phoneReplacement param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        String targetMobile = param.getTargetMobile();
        String smsCode = param.getSmsCode();
        //校验验证码
        if (!smsService.check(targetMobile, smsCode)) {
            throw new VerificationCodeNotMatchException();
        }
        //换手机号，手机号绑定多少账号未做
        User user = userService.getById(uid);
        if (Objects.nonNull(user)) {
            user.setPhone(targetMobile);
            userService.updateById(user);
        }
        QueryWrapper<Userinfo> userinfoQueryWrapper = new QueryWrapper<Userinfo>().eq("uid", uid);
        Userinfo userinfo = userinfoService.getOne(userinfoQueryWrapper);
        if (Objects.nonNull(userinfo)) {
            userinfo.setPhone(targetMobile);
            userinfoService.updateUserinfo(userinfo);
        }
        return Result.success();
    }


//    @ApiOperation("设置ip省份")
//    @PostMapping("/setIpProvince")
//    public Result<Void> setIpProvince(@RequestHeader Map<String, String> headers) {
//        Long uid = userService.getUidByToken(getToken(headers));
//
//        List<Userinfo> userinfos = userinfoService.list();
//        for (Userinfo userinfo : userinfos) {
//            String ip1 = userinfo.getIp();
//            if (StringUtils.isNotBlank(ip1)){
//                userinfo.setIpCity(ipLocationUtil.getIpInfo(ip1).getProvince());
//                userinfoService.updateById(userinfo);
//            }
//        }
//
//        return Result.success();
//    }



    private String optionalIpCity(String ip, boolean province) {
        if (ipLocationUtil == null) return null;
        var location = ipLocationUtil.getIpInfo(ip);
        return location == null ? null : province ? location.getProvince() : location.getCity();
    }

    private String displayIcon(String icon) {
        if (StringUtils.isBlank(icon) || icon.startsWith("http")) return icon;
        String domain = ossProperties == null ? null : ossProperties.getImgDomain();
        return StringUtils.isBlank(domain) ? icon : domain + icon;
    }
}
