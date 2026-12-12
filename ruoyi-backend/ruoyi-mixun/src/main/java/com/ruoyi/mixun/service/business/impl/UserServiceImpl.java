package com.ruoyi.mixun.service.business.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.mixun.common.utils.StringUtils;
import com.ruoyi.mixun.common.utils.ip.IpLocationUtil;
import com.ruoyi.mixun.common.utils.ip.IpUtils;
import com.ruoyi.mixun.constant.EventTypeEnum;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.model.UserTiktokInfo;
import com.ruoyi.mixun.model.Userinfo;
import com.ruoyi.mixun.dto.ApiUserInfoDTO;
import com.ruoyi.mixun.dto.UserLoginResultDTO;
import com.ruoyi.mixun.dto.business.UserLoginReply;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.exception.TokenGenerationFailException;
import com.ruoyi.mixun.exception.UserLoginException;
import com.ruoyi.mixun.exception.WxUserApiException;
import com.ruoyi.mixun.mapper.UserMapper;
import com.ruoyi.mixun.mapper.UserWxInfoMapper;
import com.ruoyi.mixun.security.UserTokenOperator;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.service.kafka.ChannelKafkaSendFacadeService;
import com.ruoyi.mixun.util.jiguang.JiGuangLogin;
import com.ruoyi.mixun.util.jiguang.JiGuangVerifyResult;
import com.ruoyi.mixun.util.tiktok.dto.TikTokSessionKeyDTO;
import com.ruoyi.mixun.util.tiktok.dto.TikTokUserInfoDTO;
import com.ruoyi.mixun.util.weixin.WxLoginResultDTO;
import com.ruoyi.mixun.util.weixin.WxLoginV2;
import com.ruoyi.mixun.util.weixin.WxUserInfoResultDTO;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 登录信息Service业务层处理
 *
 * @author ruoyi
 * @date 2022-11-18
 */
@Slf4j
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.UserServiceImpl")
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private IUserinfoService userinfoService;
    @Autowired
    private IUserWalletBalanceService userWalletBalanceService;
    @Autowired
    private UserTokenOperator userTokenOperator;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired(required=false)
    private IpLocationUtil ipLocationUtil;
    @Autowired
    private UserTiktokInfoDao userTiktokInfoDao;
    @Autowired
    private UserValidator userValidator;
    @Autowired
    private ChannelKafkaSendFacadeService channelKafkaSendFacadeService;
    @Autowired
    private WxLoginV2 wxLoginV2;
    //    @Autowired
//    private AppInfoService appInfoService;
    @Autowired
    private UserWxInfoMapper userWxInfoMapper;
    @Autowired
    private JiGuangLogin jiGuangLogin;
    @Autowired
    private IEventTrackLogService eventTrackLogService;
    @Autowired
    private MiniAppInfoDao miniAppInfoDao;
    @Autowired
    private UserCancelRecordService userCancelRecordService;


    /**
     * 缓存获取单个用户
     *
     * @param id
     * @return
     */
    @Override
    @Cacheable(value = {"users"}, key = "#id", unless = "#result == null")
    public User getUserByIdWithCache(Long id) {
        return baseMapper.selectById(id);
    }


    /**
     * 微信登录
     *
     * @param wxLoginResultDTO
     * @param commonParam
     * @param inviterUid
     * @return
     */
    @Override
    @com.ruoyi.mixun.integration.MixunTransactional
    public UserLoginResultDTO loginByWx(WxLoginResultDTO wxLoginResultDTO, CommonParam commonParam, Long inviterUid) {
//        if (commonParam != null && org.apache.commons.lang3.StringUtils.isNotBlank(commonParam.getDeviceId())) {
//            if (userDeviceBlacklistService.contains(commonParam.getDeviceId())) {
//                throw new CustomException("设备受限");
//            }
//        }

//        // 设备封禁要分包控制
//        userValidator.validateDeviceForbidden(commonParam);
        String appId = miniAppInfoDao.getMiniAppInfo(commonParam.getMiniAppId(), commonParam.getPlatType()).getAppId();

        // 注册标记
        int regFlag = 0;

        try {
            String openId = wxLoginResultDTO.getOpenId();
            String unionId = wxLoginResultDTO.getUnionId();
            log.info("微信登录V2: openId: {}, unionId:{}, commonParam:{}, inviterUid:{}", openId, unionId,
                    commonParam, inviterUid);

            String wxNickname;
            String wxAvatar;
//            UserWxInfo userWxInfo = ChainWrappers.queryChain(userWxInfoMapper).eq("open_id", openId).one();
            User user = selectByMobileOrOpenid(null, null, unionId);
            Long uid = null;
            if (user == null) {
//                boolean regLimit = checkIpRegLimit(ip);
//                if (regLimit) {
//                    log.error("注册被限制 >> openId:{}, unionId:{}, ip:{}", openId, unionId, ip);
//                    throw new RegisterLimitationException();
//                }

//                int regLimitVal = getRegLimitVal();
//                if (regLimitVal == RegLimitConstant.LIMIT_ALL) {
//                    throw new RegisterLimitationException();
//                }

                WxUserInfoResultDTO wxUserInfoResultDTO = wxLoginV2.getUserInfo(wxLoginResultDTO.getAccessToken(),
                        wxLoginResultDTO.getOpenId());
                if (!wxUserInfoResultDTO.getSuccess()) {
                    throw new WxUserApiException("调用微信获取用户信息API出现异常: " + wxLoginResultDTO.getErrMsg());
                }

                // 设置返回给客户端的微信昵称和头像
                wxNickname = wxUserInfoResultDTO.getNickname();
                wxAvatar = wxUserInfoResultDTO.getHeadImgUrl();


                // 用户不存在，创建用户
                user = createUserByWx(wxUserInfoResultDTO, inviterUid, commonParam, appId);
                uid = user.getUid();
                initUserOtherInfo(uid);
                regFlag = 1;

                /*final String ch = StringUtils.isBlank(commonParam.getCh()) ? "" : commonParam.getCh();
                final String imei = StringUtils.isBlank(commonParam.getImei()) ? "" : commonParam.getImei();
                final String mac = StringUtils.isBlank(commonParam.getMac()) ? "" : commonParam.getMac();
                final String oaid = StringUtils.isBlank(commonParam.getOaid()) ? "" : commonParam.getOaid();

                if (TransactionSynchronizationManager.isActualTransactionActive()) {
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter() {
                        @Override
                        public void afterCommit() {
                            doAfterRegister(commonParam, ip, appId, user, ch, imei, mac, oaid);
                        }
                    });
                } else {
                    //同步给映客、荣誉升级任务、推送给渠道统计
                    doAfterRegister(commonParam, ip, appId, user, ch, imei, mac, oaid);
                }*/
                // 注册事件放到初次填写性别时
                // channelKafkaSendFacadeService.sendKafkaChannelUserRegister(uid, commonParam, user);

                // 发送用户注册事件，异步处理后面的逻辑
//                sendRegisterEvent(uid, inviterUid, commonParam, commonParam.getIp(), appId, null);
                eventTrackLogService.insert(uid, "wx_register", EventTypeEnum.user_register, commonParam);
            } else {
                uid = user.getUid();
                // 设置返回给客户端的微信昵称和头像
                wxNickname = user.getNickname();
                wxAvatar = user.getIcon();

//                user = getUserByIdWithCache(uid);
//                checkLoginLimit(commonParam.getIp(), user);

//                // 判断用户是否有登录权限
                userValidator.validateLoginForbidden(uid);
                // 回流：当前登录的ch和以前的ch不一样，修改ch，且修改注册时间为当前时间
//                needUpdateChAndRegTime(commonParam, ip, appId, uid);
                eventTrackLogService.insert(uid, "wx_login", EventTypeEnum.user_login, commonParam);
            }
//            User user = getUserByIdWithCache(uid);
//            channelKafkaSendFacadeService.sendKafkaChannelUserLogin(uid, commonParam, user);
            //添加token
            String token = userTokenOperator.addUserToken(uid);

            //构建返回
            UserLoginResultDTO userLoginResultDTO = new UserLoginResultDTO();
            userLoginResultDTO.setToken(token);
//            userLoginResultDTO.setR(regFlag);
            userLoginResultDTO.setWxNickname(wxNickname);
            userLoginResultDTO.setWxAvatar(wxAvatar);

//            userDeviceInfoService.add(uid, commonParam, ip, appId);
            return userLoginResultDTO;
        } catch (Exception e) {
            log.error("调用微信API出现异常", e);
            throw new WxUserApiException("调用微信API出现异常: " + e.getMessage());
        }
    }


    private User createUserByWx(WxUserInfoResultDTO wxUserInfoResultDTO, Long inviterUid, CommonParam commonParam, String appId) {
//        Long appId = appInfoService.getAppId(commonParam.getPkg());

        String openid = wxUserInfoResultDTO.getOpenId();
        String unionId = wxUserInfoResultDTO.getUnionId();
        String nickname = wxUserInfoResultDTO.getNickname();
        String avatarUrl = wxUserInfoResultDTO.getHeadImgUrl();
        String city = wxUserInfoResultDTO.getCity();


        String ch = "";
        String ver = "";
        if (commonParam != null) {
            if (org.apache.commons.lang3.StringUtils.isNotBlank(commonParam.getCh())) {
                ch = commonParam.getCh();
            }
            if (org.apache.commons.lang3.StringUtils.isNotBlank(commonParam.getVer())) {
                ver = commonParam.getVer();
            }
        }

        // 用户不存在，创建用户
        User user = new User();
        //默认昵称
//        user.setNickname(StringUtil.generateRandomNickname());
//        user.setRegType(RegType.WECHAT);
//        user.setUserType(UserType.getUserTypeByVer(ver));
//        user.setRegTime(new Date());
//        user.setUpdateTime(new Date());
        user.setOpenidMp(openid);
        user.setUnionid(unionId);
        user.setNickname(nickname);
        user.setIcon(avatarUrl);
        if (inviterUid != null && inviterUid > 0) {
            user.setShareUid(inviterUid);
        }
        user.setCh(ch);
        boolean result = save(user);
        log.info("微信注册用户 [addUser] ==> {} | {}", user, result);

        if (!result) {
            log.error("用户创建失败, wxInfo={}, inviterUid={}, ch={}, ver={}, appId={}",
                    wxUserInfoResultDTO, inviterUid, ch, ver, appId);
            throw new CustomException("用户创建失败");
        }
        Long uid = user.getUid();
        //初始化用户一些信息
        initUserOtherInfo(uid);

        Userinfo userinfo = new Userinfo();
        userinfo.setUid(uid);
        userinfo.setNickname(nickname);
        userinfo.setIcon(avatarUrl);
//        userinfo.setPhone(phoneNumber);
//                userinfo.setSex(sex);
        userinfo.setCity(city);
        userinfo.setIp(commonParam.getIp());
        userinfo.setIpCity(optionalIpCity(commonParam.getIp(), false));
        if (userinfoService.insertUserinfo(userinfo) < 1) {
            throw new CustomException("初始化用户资料失败");
        }
        //钱包积分
        Boolean hasCanceled = userCancelRecordService.hasCanceled(uid);
        if(!hasCanceled)userWalletBalanceService.addFreePoints(uid, 20);
        if (Objects.nonNull(commonParam) && commonParam.getPlatType() == 4) {
            ApiUserInfoDTO userInfoDTO = new ApiUserInfoDTO();
            userInfoDTO.setSex(userinfo.getSex());
            userInfoDTO.setRegTime(new Date());
            userInfoDTO.setRtCity(userinfo.getCity());
            channelKafkaSendFacadeService.sendKafkaChannelUserRegister(uid, commonParam, user, userInfoDTO);
        }

        // 创建userWxInfo对象
//        UserWxInfo userWxInfo = new UserWxInfo();
//        userWxInfo.setUid(uid);
//        userWxInfo.setNickname(wxUserInfoResultDTO.getNickname());
//        userWxInfo.setSex(wxUserInfoResultDTO.getSex() == 1 ? "M" : "F");
//        userWxInfo.setHeadImgUrl(wxUserInfoResultDTO.getHeadImgUrl());
//        userWxInfo.setOpenId(wxUserInfoResultDTO.getOpenId());
//        userWxInfo.setUnionId(wxUserInfoResultDTO.getUnionId());
//        try {
//            int i = userWxInfoMapper.insert(userWxInfo);
//        } catch (DuplicateKeyException e) {
//            log.error("微信登录，保存微信信息唯一索引异常");
//            new CustomException("操作失败，请重试！");
//        }
//        log.info("微信注册用户 [addUserWxInfo] ==> {}", userWxInfo);

        // 添加user_app
//        UserApp userApp = new UserApp();
//        userApp.setUid(uid);
//        userApp.setAppInfoId(appId);
//        userAppService.save(userApp);

//        // 添加userChannelExchange记录
//        userChannelExchangeService.addExchangeRecord(uid, ch, ip);

        return user;
    }


    @Override
    @com.ruoyi.mixun.integration.MixunTransactional
    public UserLoginResultDTO loginByJiGuang(JiGuangVerifyResult verifyResult, CommonParam commonParam, Long inviterUid) {
        String encryptedPhone = verifyResult.getPhone();
        String mobile;
        try {
            mobile = jiGuangLogin.decryptPhone(encryptedPhone);
        } catch (Exception e) {
            throw new CustomException("极光认证异常，无法获取手机号");
        }

//        if (userMobileBlacklistService.contains(mobile)) {
//            throw new CustomException("手机号被限制");
//        }

//        if (commonParam != null && org.apache.commons.lang3.StringUtils.isNotBlank(commonParam.getDeviceId())) {
//            if (userDeviceBlacklistService.contains(commonParam.getDeviceId())) {
//                throw new CustomException("设备受限");
//            }
//        }

        log.info("极光登录V2 ==> mobile:{}, commonParam:{}, inviterUid:{}", mobile, commonParam, inviterUid);
        return createOrLoginByMobile(mobile, commonParam, inviterUid);
    }


    private UserLoginResultDTO createOrLoginByMobile(String mobile, CommonParam commonParam, Long inviterUid) {
//        // 设备封禁要分包控制
//        userValidator.validateDeviceForbidden(commonParam);

        // 注册标记
        int regFlag = 0;

        String ch = org.apache.commons.lang3.StringUtils.isBlank(commonParam.getCh()) ? "" : commonParam.getCh();
        String ver = org.apache.commons.lang3.StringUtils.isBlank(commonParam.getVer()) ? "" : commonParam.getVer();
        String appId = miniAppInfoDao.getMiniAppInfo(commonParam.getMiniAppId(), commonParam.getPlatType()).getAppId();
        //是否已经注册
        User user = selectNormalUserByMobile(mobile);
        if (user == null) {
            //添加用户
//            boolean regLimit = checkIpRegLimit(ip);
//            if (regLimit) {
//                log.error("注册被限制 >> mobile:{}, ip:{}, appId:{}", mobile, ip, appId);
//                throw new RegisterLimitationException();
//            }

//            int regLimitVal = getRegLimitVal();
//            if (regLimitVal == RegLimitConstant.LIMIT_ALL) {
//                throw new RegisterLimitationException();
//            }
            User user1 = selectByMobile(mobile);
            if (Objects.nonNull(user1)) {
                userValidator.validateRegForbidden(user1.getUid());
            }

            // 用户不存在，创建用户
            user = createUserByMobile(mobile, inviterUid, ch, ver, appId, commonParam);
            Long uid = user.getUid();
            initUserOtherInfo(user.getUid());
            regFlag = 1;

            /*final String imei = StringUtils.isBlank(commonParam.getImei()) ? "" : commonParam.getImei();
            final String mac = StringUtils.isBlank(commonParam.getMac()) ? "" : commonParam.getMac();
            final String oaid = StringUtils.isBlank(commonParam.getOaid()) ? "" : commonParam.getOaid();
            final User _user = user;
            if (TransactionSynchronizationManager.isActualTransactionActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter() {
                    @Override
                    public void afterCommit() {
                        //同步给映客、荣誉升级任务、推送给渠道统计
                        doAfterRegister(commonParam, ip, appId, _user, ch, imei, mac, oaid);

                    }
                });
            } else {
                //同步给映客、荣誉升级任务、推送给渠道统计
                doAfterRegister(commonParam, ip, appId, _user, ch, imei, mac, oaid);
            }*/
            // 注册的事件放到初次填写性别时
            // channelKafkaSendFacadeService.sendKafkaChannelUserRegister(user.getId(), commonParam, user);


            // 发送用户注册事件，异步处理后面的逻辑
//            sendRegisterEvent(user.getUid(), inviterUid, commonParam, ip, appId, mobile);
            eventTrackLogService.insert(uid, "mobile_register", EventTypeEnum.user_register, commonParam);
        } else {
            Long uid = user.getUid();
//            checkLoginLimit(ip, user);
//            // 判断用户是否有登录权限，注册、禁登
            userValidator.validateLoginForbidden(user.getUid());

            // 回流：当前登录的ch和以前的ch不一样，修改ch，且修改注册时间为当前时间
            if (org.apache.commons.lang3.StringUtils.isNotBlank(ch) && !ch.equalsIgnoreCase(user.getCh())) {
//                needUpdateChAndRegTime(commonParam, ip, appId, user.getId());
            }
            eventTrackLogService.insert(uid, "mobile_login", EventTypeEnum.user_login, commonParam);
        }
        channelKafkaSendFacadeService.sendKafkaChannelUserLogin(user.getUid(), commonParam, user);
        //记录userAppVer
//        userAppVerOperator.handle(user.getUid(), commonParam);

        // 产生token
        String token = userTokenOperator.addUserToken(user.getUid());
        if (org.apache.commons.lang3.StringUtils.isEmpty(token)) {
            throw new TokenGenerationFailException();
        }
        //活跃上线
//        userOnlineCache.addOnline(user);
        UserLoginResultDTO userLoginResultDTO = new UserLoginResultDTO();
        userLoginResultDTO.setToken(token);
//        userLoginResultDTO.setR(regFlag);
//        userDeviceInfoService.add(user.getId(), commonParam, ip, appId);
        return userLoginResultDTO;
    }


    private User createUserByMobile(String mobile, Long inviterUid, String ch, String ver, String appId, CommonParam commonParam) {
        String nickname = "手机用户";
        String icon = "prod/common/avatar.png";

        // 用户不存在，创建用户
        User user = new User();
//        user.setNickname(StringUtil.generateRandomNickname());
        user.setNickname(nickname);
        user.setPhone(mobile);
        user.setIcon(icon);
//        user.setRegType(RegType.MOBILE);
//        user.setUserType(UserType.getUserTypeByVer(ver));
//        user.setRegTime(new Date());
//        user.setUpdateTime(new Date());
        if (inviterUid != null && inviterUid > 0) {
            user.setShareUid(inviterUid);
        }
        user.setCh(ch);
        boolean result = save(user);
        log.info("手机号注册用户 ==> {} | {}", user, result);
        Long uid = user.getUid();
        if (!result) {
            log.error("用户创建失败, mobile={}, inviterUid={}, ch={}, ver={}, appId={}", mobile, inviterUid, ch, ver, appId);
            throw new CustomException("用户创建失败");
        }

        //初始化用户一些信息
        initUserOtherInfo(uid);
        Userinfo userinfo = new Userinfo();
        userinfo.setUid(uid);
        userinfo.setNickname(nickname);
        userinfo.setIcon(icon);
        userinfo.setPhone(mobile);

        String ip = IpUtils.getIpAddr(ServletUtils.getRequest());
        userinfo.setIp(ip);
//        userinfo.setIpCity(optionalIpCity(ip, false));
        userinfo.setIpCity(optionalIpCity(ip, true));
        if (userinfoService.insertUserinfo(userinfo) < 1) {
            throw new CustomException("初始化用户资料失败");
        }

        ApiUserInfoDTO userInfoDTO = new ApiUserInfoDTO();
        userInfoDTO.setSex(userinfo.getSex());
        userInfoDTO.setRegTime(new Date());
        userInfoDTO.setRtCity(userinfo.getCity());
        channelKafkaSendFacadeService.sendKafkaChannelUserRegister(uid, commonParam, user, userInfoDTO);

        // 添加user_app
//        UserApp userApp = new UserApp();
//        userApp.setUid(user.getId());
//        userApp.setAppInfoId(appId);
//        userAppService.save(userApp);

//        // 添加userChannelExchage记录
//        userChannelExchangeService.addExchangeRecord(user.getId(), ch, ip);

        return user;
    }

    @Override
    @com.ruoyi.mixun.integration.MixunTransactional
    public UserLoginReply loginByTikTok(TikTokSessionKeyDTO tikTokSessionKeyDTO, CommonParam commonParam) throws InterruptedException {

        String sex = "0";
        String nickname = "抖音用户";
        String avatar = "prod/common/avatar.png";
        TikTokUserInfoDTO tikTokUserInfoDTO = TikTokUserInfoDTO.builder()
                .openId(tikTokSessionKeyDTO.getOpenId())
                .unionId(tikTokSessionKeyDTO.getUnionId())
                .nickname(nickname)
                .avatar(avatar)
                .sex(sex)
                .build();
        //防止并发登录
        RLock lock = redissonClient.getLock(RedisKeys.R1_TIKTOK_LOGIN_LOCK + tikTokSessionKeyDTO.getOpenId());
        // 注册标记
        int regFlag = 0;
        try {

            if (!lock.tryLock(3L, 5L, TimeUnit.SECONDS)) {
                log.warn("抖音授权登录异常:重复登录 -> openId:{}", tikTokSessionKeyDTO.getOpenId());
                throw new WxUserApiException("重复登录");
            }

//            String linkId = StrUtil.blankToDefault(commonParam.getLinkId(), "");
//            IpInfo ipInfo = ipLocationUtil.getIpInfo(commonParam.getIp());
            String openId = tikTokSessionKeyDTO.getOpenId();
            String unionId = tikTokSessionKeyDTO.getUnionId();
            log.info("抖音登录: openId: {}, unionId:{}", openId, unionId);
            UserTiktokInfo userTiktokInfo = userTiktokInfoDao.lambdaQuery().eq(UserTiktokInfo::getOpenId, openId).last("limit 1").one();
            Long uid = null;
            if (userTiktokInfo == null) {
                //新注册
                // 用户不存在，创建用户
                User user = createUserByTikTok(tikTokUserInfoDTO, commonParam);
                uid = user.getUid();
                // 添加userChannelExchange记录
//                userLinkIdExchangeService.addExchangeRecord(uid, user.getRegLinkId(), user.getRegTime(), ipInfo, commonParam.getUa(), commonParam.getDeptId());
                //初始化用户一些信息
                initUserOtherInfo(uid);
                regFlag = 1;
                //注册同步给推广
//                if (TransactionSynchronizationManager.isActualTransactionActive()) {
//                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter() {
//                        @Override
//                        public void afterCommit() {
//                            promoteCallbackService.onRegister(user, commonParam, ipInfo, openId);
//                        }
//                    });
//                } else {
//                    promoteCallbackService.onRegister(user, commonParam, ipInfo, openId);
//                }
                if (Objects.nonNull(commonParam) && commonParam.getPlatType() == 4) {
                    ApiUserInfoDTO userInfoDTO = new ApiUserInfoDTO();
                    userInfoDTO.setSex(userTiktokInfo.getSex());
                    userInfoDTO.setRegTime(new Date());
//                userInfoDTO.setRtCity(userTiktokInfo.getCity());
                    channelKafkaSendFacadeService.sendKafkaChannelUserRegister(uid, commonParam, user, userInfoDTO);
                }
            } else {
                //判断用户是否有登录权限，注册、禁登
                userValidator.validateLoginForbidden(userTiktokInfo.getUid());

                uid = userTiktokInfo.getUid();
                User user = getById(uid);
                // 当前登录的linkId和以前的LinkId不一样，修改ch，且修改注册时间为当前时间
//                if (org.apache.commons.lang3.StringUtils.isNotBlank(linkId) && !linkId.equals(user.getLastLinkId())) {
                //linkId变更， 回流注册
                //@since1.6.0 添加deptId
//                    Long deptId = getDeptId(commonParam.getMaAppid(), linkId, user.getUid());
//                    commonParam.setDeptId(deptId);
//                    this.userLinkIdChange(user, commonParam, openId);
//                }
            }

            String token = userTokenOperator.addUserToken(uid);
            UserLoginReply userLoginReply = new UserLoginReply();
            userLoginReply.setToken(token);
            userLoginReply.setRegFlag(regFlag);
            userLoginReply.setNickname(nickname);
            userLoginReply.setAvatar(avatar);
            userLoginReply.setPaid(userWalletBalanceService.checkPaid(uid));
            userLoginReply.setOpenId(openId);
            userLoginReply.setUid(uid);

            return userLoginReply;
        } catch (Exception e) {
            log.error("调用抖音授权API出现异常", e);
            throw e;
        } finally {
            if (lock.isLocked()) {
                lock.unlock();
            }
        }
    }


    private User createUserByTikTok(TikTokUserInfoDTO ttUserInfo, CommonParam commonParam) {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        String nickname = StrUtil.blankToDefault(ttUserInfo.getNickname(), "");
        String avatarUrl = StrUtil.blankToDefault(ttUserInfo.getAvatar(), "");

        //创建用户
        User user = new User();
        user.setNickname(nickname);
        user.setIcon(avatarUrl);
//        user.setRegType(RegTypeConst.TIKTOK);
//        user.setSex("");
        user.setCreateTime(new Date());
//        user.setUpdateTime(now);
        if (commonParam.getShareUid() != null && commonParam.getShareUid() > 0) {
            user.setShareUid(commonParam.getShareUid());
        }
        if (Objects.nonNull(commonParam)) user.setCh(commonParam.getCh());
        boolean result = save(user);
        log.info("抖音注册用户 [addUser] ==> {} | {}", user, result);
        if (!result) {
            log.warn("用户创建失败: ttUserInfo={}", ttUserInfo);
            throw new UserLoginException("登录失败:用户创建失败");
        }
        //初始化用户一些信息
        initUserOtherInfo(user.getUid());

        Userinfo userinfo = new Userinfo();
        userinfo.setUid(user.getUid());
        userinfo.setNickname(nickname);
        userinfo.setIcon(avatarUrl);
//        userinfo.setPhone(phoneNumber);
//                userinfo.setSex(sex);
//        userinfo.setCity(city);
        String ip = IpUtils.getIpAddr(ServletUtils.getRequest());
        userinfo.setIp(ip);
        userinfo.setIpCity(optionalIpCity(ip, false));
        if (userinfoService.insertUserinfo(userinfo) < 1) {
            throw new CustomException("初始化用户资料失败");
        }

        //钱包积分
        Boolean hasCanceled = userCancelRecordService.hasCanceled(user.getUid());
        if(!hasCanceled) userWalletBalanceService.addFreePoints(user.getUid(), 20);

        Long uid = user.getUid();
        UserTiktokInfo userTiktokInfo = new UserTiktokInfo();
        userTiktokInfo.setUid(uid);
        userTiktokInfo.setMaAppid(commonParam.getMiniAppId());
        userTiktokInfo.setNickname(StrUtil.blankToDefault(ttUserInfo.getNickname(), ""));
        userTiktokInfo.setHeadImgUrl(StrUtil.blankToDefault(ttUserInfo.getAvatar(), ""));
        userTiktokInfo.setSex(ttUserInfo.getSex());
        userTiktokInfo.setOpenId(ttUserInfo.getOpenId());
        userTiktokInfo.setUnionId(ttUserInfo.getUnionId());
        userTiktokInfoDao.save(userTiktokInfo);
        log.info("抖音注册用户 [addUserTikTokInfo] ==> {}", userTiktokInfo);
        return user;
    }


    @Override
    public Long getUidByToken(String token) {
        Long uid = userTokenOperator.getUidByToken(token);
        if (uid == null) {

            throw new CustomException("请重新登录");
        }
        return uid;
    }

    /**
     * 查询登录信息
     *
     * @param userid 登录信息主键
     * @return 登录信息
     */
    @Override
    public User selectUserByUserid(Long userid) {
        return userMapper.selectUserByUserid(userid);
    }

    /**
     * 查询登录信息列表
     *
     * @param user 登录信息
     * @return 登录信息
     */
    @Override
    public List<User> selectUserList(User user) {
        return userMapper.selectUserList(user);
    }

    /**
     * 新增登录信息
     *
     * @param user 登录信息
     * @return 结果
     */
    @Override
    public int insertUser(User user) {
        return userMapper.insertUser(user);
    }

    /**
     * 修改登录信息
     *
     * @param user 登录信息
     * @return 结果
     */
    @Override
    public int updateUser(User user) {
        return userMapper.updateUser(user);
    }

    /**
     * 批量删除登录信息
     *
     * @param userids 需要删除的登录信息主键
     * @return 结果
     */
    @Override
    public int deleteUserByUserids(Long[] userids) {
        return userMapper.deleteUserByUserids(userids);
    }

    /**
     * 删除登录信息信息
     *
     * @param userid 登录信息主键
     * @return 结果
     */
    @Override
    public int deleteUserByUserid(Long userid) {
        return userMapper.deleteUserByUserid(userid);
    }

    @Override
    public int insertinfo(Map<String, Object> info) {
        return userMapper.insertinfo(info);
    }

    @Override
    public int insert(User user) {
        return userMapper.insert(user);
    }

    /**
     * 初始化用户相关信息
     *
     * @param uid - 用户uid
     */
    @Override
    @com.ruoyi.mixun.integration.MixunTransactional
    public void initUserOtherInfo(Long uid) {
        // 初始化用户余额信息
        if (!userWalletBalanceService.initBalance(uid)) {
            throw new CustomException("初始化账户信息失败");
        }
    }

    /*查询登录*/
    @Override
    public List selectOpenid(Map<String, Object> info) {
        return userMapper.selectOpenid(info);
    }


    @Override
    public User selectByOpenid(String openid) {
        LambdaQueryWrapper<User> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(User::getOpenid, openid);
        return getOne(wrapper);
    }

    @Override
    public User selectNormalUserByMobile(String mobile) {
        LambdaQueryWrapper<User> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(User::getPhone, mobile);
        wrapper.eq(User::getStatus, 0);
        return getOne(wrapper);
    }

    @Override
    public User selectNormalUserByPassword(String mixunId) {
        LambdaQueryWrapper<User> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(User::getMixunId, mixunId);
        wrapper.eq(User::getStatus, 0);
        return getOne(wrapper);
    }

    @Override
    public User selectByMixunId(String mixunId) {
        LambdaQueryWrapper<User> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(User::getMixunId, mixunId);
        return getOne(wrapper);
    }

    @Override
    public User selectByMobile(String mobile) {
        LambdaQueryWrapper<User> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(User::getPhone, mobile);
        return getOne(wrapper);
    }


    @Override
    public User selectByMobileOrOpenid(String mobile, String openid, String unionId) throws Exception {
        if (StringUtils.isBlank(mobile) && StringUtils.isBlank(openid)
                && StringUtils.isBlank(unionId)) {
            throw new RuntimeException("手机号或openid或unionId不能为空");
        }
        LambdaQueryWrapper<User> wrapper = Wrappers.lambdaQuery();
        wrapper.nested(i -> i.eq(StringUtils.isNotBlank(mobile), User::getPhone, mobile)
                .or().eq(StringUtils.isNotBlank(openid), User::getOpenid, openid)
                .or().eq(StringUtils.isNotBlank(unionId), User::getUnionid, unionId));

        return getOne(wrapper);
    }


    /*添加我们的昵称和头像*/
    @Override
    public List selectname(String otheropenid) {
        return userMapper.selectname(otheropenid);
    }


    /*查询用户的电话号码*/
    @Override
    public String selectPhone(String preopenid) {
        return userMapper.selectPhone(preopenid);
    }

    /*查询我们的登录信息*/
    @Override
    public List selectuserid(Map<String, Object> info) {
        return userMapper.selectuserid(info);
    }

    //查询有无当前账号
    @Override
    public List selectis(String openid) {
        return userMapper.selectis(openid);
    }

    @Override
    public List selectuserinfo(Map<String, Object> info) {
        return userMapper.selectuserinfo(info);
    }

    //查询昵称和头像
    @Override
    public List<Map> selectinfo(Map<String, Object> info) {
        return userMapper.selectinfo(info);
    }

    //查询会员积分
    @Override
    public String selectmemberpoints(Map<String, Object> info) {
        return userMapper.selectmemberpoints(info);
    }

    //提现积分
    @Override
    public String selectsignpoints(Map<String, Object> info) {
        return userMapper.selectsignpoints(info);
    }

    //手机号查询openid
    @Override
    public String selectopenidh5(Map<String, Object> info) {
        return userMapper.selectopenidh5(info);
    }

    //查询我们的用户信息
    @Override
    public String selectphoneinfo(String unionId) {
        return userMapper.selectphoneinfo(unionId);
    }

    //获取红包
    @Override
    public String getred() {
        return userMapper.getred();
    }

    //红包数量减一
    @Override
    public int updateredok(Map<String, Object> info) {
        return userMapper.updateredok(info);
    }

    //添加我们的绑定关系
    @Override
    public int insertbindinfo(HashMap<String, Object> map) {
        return userMapper.insertbindinfo(map);
    }

    //查询之前是否有
    @Override
    public List<Map> selecthavebind(HashMap<String, Object> map) {
        return userMapper.selecthavebind(map);
    }

    //查询openid
    @Override
    public String selectOpenidby(String phone) {
        return userMapper.selectOpenidby(phone);
    }

    //ok
    @Override
    public List<Map> selectredok(String s) {
        return userMapper.selectredok(s);
    }

    //查询红包
    @Override
    public Map<String, Object> getredok() {
        return userMapper.getredok();
    }

    //查询编号
    @Override
    public String selectId(String phone) {
        return userMapper.selectId(phone);
    }

    @Override
    public void logout(String token) {
        userTokenOperator.deleteUserToken(token);
        // 更新用户状态为“离线”
        // updateUserOnlineStatus(uid, false, System.currentTimeMillis());
    }



    private String optionalIpCity(String ip, boolean province) {
        if (ipLocationUtil == null) return null;
        var location = ipLocationUtil.getIpInfo(ip);
        return location == null ? null : province ? location.getProvince() : location.getCity();
    }
}
