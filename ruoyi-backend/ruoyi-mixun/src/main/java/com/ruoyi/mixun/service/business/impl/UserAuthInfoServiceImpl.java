package com.ruoyi.mixun.service.business.impl;

import cn.hutool.core.util.IdcardUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.ChainWrappers;
import com.ruoyi.mixun.constant.AuditStatus;
import com.ruoyi.mixun.model.UserAuthInfo;
import com.ruoyi.mixun.model.UserWalletBalance;
import com.ruoyi.mixun.model.Userinfo;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.exception.UserAuthInfoEmptyException;
import com.ruoyi.mixun.mapper.UserAuthInfoMapper;
import com.ruoyi.mixun.mapper.UserinfoMapper;
import com.ruoyi.mixun.security.Crypto;
import com.ruoyi.mixun.service.business.IUserWalletBalanceService;
import com.ruoyi.mixun.service.business.IUserinfoService;
import com.ruoyi.mixun.service.business.UserAuthInfoService;
import com.ruoyi.mixun.util.aliyun.CheckService;
import com.ruoyi.mixun.util.crypto.AESCrypto;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.UserAuthInfoServiceImpl")
@Slf4j
public class UserAuthInfoServiceImpl extends ServiceImpl<UserAuthInfoMapper, UserAuthInfo>
        implements UserAuthInfoService {

    @Value("${spring.profiles.active:}")
    private String activeProfile;
    @Value("${mixun.integrations.real-name-enabled:false}")
    private boolean realNameEnabled;
    @Autowired
    IUserinfoService userinfoService;
    @Autowired
    CheckService checkService;
    @Autowired
    UserinfoMapper userinfoMapper;
    @Autowired
    UserAuthInfoMapper userAuthInfoMapper;
    @Autowired
    IUserWalletBalanceService userWalletBalanceService;

    private static final int AUTH_STATUS_NOT_CERTIFIED = 0;
    private static final int AUTH_STATUS_CERTIFIED = 1;
    private static final int AUTH_STATUS_WAITING = 2;

    /** 与现有实名调用的开关、严格生产环境及供应商配置门槛保持一致。 */
    @Override
    public boolean isRealNameAuthAvailable() {
        return realNameEnabled && "prod".equalsIgnoreCase(activeProfile)
                && checkService != null && checkService.isRealNameProviderAvailable();
    }

    @Override
    public UserAuthInfo getUserAuthInfo(Long uid) {
        QueryWrapper<UserAuthInfo> queryWrapper = Wrappers.query();
        queryWrapper.eq("uid", uid);
        return getOne(queryWrapper, false);
    }

    @Override
    public List<UserAuthInfo> listUserAuthInfoByIdCardNo(String idCardNo) {
        QueryWrapper<UserAuthInfo> queryWrapper = Wrappers.query();
        queryWrapper.eq("id_card_no", idCardNo);
        queryWrapper.in("id_card_audit_status", AuditStatus.AUDIT_WAIT, AuditStatus.AUDIT_PASS);
        return list(queryWrapper);
    }


    @Override
    public void validateIdCardNo(Long uid, String idCardNo, Boolean checkIdCardExists) {
        if (StringUtils.isBlank(idCardNo) || idCardNo.length() != 18 || !IdcardUtil.isValidCard18(idCardNo)) {
            log.error("身份证格式不正确 ==> uid:{}, idCardNo:{}", uid, idCardNo);
            throw new CustomException("身份证格式不正确，只支持18位的身份证");
        }

        if (checkIdCardExists) {
            checkIdCardExists(uid, idCardNo);
        }

        int age = 0;//周岁
        try {
            age = IdcardUtil.getAgeByIdCard(idCardNo);
        } catch (Exception e) {
            e.printStackTrace();
            log.error("身份证格式错误 ==> uid:{}, idCardNo:{}", uid, idCardNo);
            throw new CustomException("抱歉，您的身份证格式错误");
        }
//        int year = DateUtil.getYearFromIdCardNo(idCardNo);
        if (age > 60) {
            log.error("已满60岁 ==> uid:{}, idCardNo:{}", uid, idCardNo);
            throw new CustomException("抱歉，您的年龄不符合本平台的实名要求");
        }
//        int curYear = LocalDateTime.now().getYear();
        if (age < 18) {
            log.error("未满18周岁 ==> uid:{}, idCardNo:{}", uid, idCardNo);
            throw new CustomException("抱歉，您的年龄不符合本平台的实名要求");
        }
    }


    private void checkIdCardExists(Long uid, String idCardNo) {
        List<UserAuthInfo> existsUserAuthInfoList = listUserAuthInfoByIdCardNo(idCardNo);
        if (CollectionUtils.isEmpty(existsUserAuthInfoList)) {
            return;
        }
        if (existsUserAuthInfoList.size() >= 5) {
            throw new CustomException("身份证号已绑定超过5个账号，超过限制");
        }
//        UserAuthInfo userAuthInfo = existsUserAuthInfoList.get(0);
//        if (!userAuthInfo.getUid().equals(uid)) {
//            throw new CustomException("认证失败，您的身份证已经被其他账号绑定");
//        }else if (userAuthInfo.getUid().equals(uid)){
//            throw new CustomException("身份证号已提交认证");
//        }
    }

    @Override
    public Boolean authByRealName(Long uid, String realName, String idCardNo, String mobile) throws Exception {
        // 非生产profile原逻辑会跳过供应商校验，不能作为本地真实认证或奖励入口。
        if (!realNameEnabled || !"prod".equalsIgnoreCase(activeProfile)) throw new CustomException("实名认证暂未启用或未配置");
        //校验身份证号是否已经添加
        validateIdCardNo(uid, idCardNo, true);

        // 调用易盾实证认证服务
        if ("prod".equalsIgnoreCase(activeProfile)) {
//            YDIdCardCheckResult checkResult = yidunService.idCardCheck(uid.toString(), realName, idCardNo, null, null, null);
//            if (checkResult.getResult().getStatus() != 1) {
//                return false;
//            }
            //调用阿里云接口
            boolean b = checkService.idCardMobileUserNameCheck(idCardNo, mobile, realName);
            if (!b) {
                return b;
            }
        }

        // 易盾认证通过写入数据表
        UserAuthInfo userAuthInfo = new UserAuthInfo();
        userAuthInfo.setUid(uid);
        userAuthInfo.setRealName(realName);
        // TODO 身份证加密存储
        Crypto crypto = new AESCrypto();
        String idCardNoDb = crypto.encrypt(idCardNo);
        userAuthInfo.setIdCardNo(idCardNoDb);
        QueryWrapper<UserAuthInfo> infoQueryWrapper = new QueryWrapper<UserAuthInfo>().eq("id_card_no", idCardNo).eq("uid", uid);
        UserAuthInfo userAuthInfoDb = userAuthInfoMapper.selectOne(infoQueryWrapper);
        if(Objects.isNull(userAuthInfoDb)){
            QueryWrapper<UserWalletBalance> balanceQueryWrapper = new QueryWrapper<UserWalletBalance>().eq("uid", uid);
            UserWalletBalance one = userWalletBalanceService.getOne(balanceQueryWrapper);
            if(Objects.nonNull(one)){
                one.setFreePoints(one.getFreePoints() + 10);
                userWalletBalanceService.updateById(one);
            }
        }

        int affectedRows = saveOrUpdateByUid(userAuthInfo);
        if (affectedRows == 1) {
            // 设置user表initialized
            return ChainWrappers.lambdaUpdateChain(userinfoMapper)
                    .set(Userinfo::getInitialized, 1)
                    .eq(Userinfo::getUid, uid)
                    .update();
        }
        return false;
    }

    @Override
    public Boolean authByIdCard(Long uid, String idCardFrontImgUrl, String idCardBackImgUrl, Integer type) {
        UserAuthInfo userAuthInfo =
                ChainWrappers.lambdaQueryChain(getBaseMapper()).eq(UserAuthInfo::getUid, uid).one();
        if (userAuthInfo != null) {
            Long id = userAuthInfo.getId();
            String realName = userAuthInfo.getRealName();
            String idCardNo = userAuthInfo.getIdCardNo();

            if (StringUtils.isBlank(realName) || StringUtils.isBlank(idCardNo)) {
                throw new UserAuthInfoEmptyException();
            }

            // 调用易盾实证认证服务
//            if ("prod".equalsIgnoreCase(activeProfile)) {
//                YDIdCardCheckResult checkResult = yidunService.idCardCheck(String.valueOf(uid), realName, idCardNo,
//                        idCardFrontImgUrl, idCardBackImgUrl, null);
//                if (checkResult.getResult().getStatus() != 1) {
//                    return false;
//                }
//            }

            return ChainWrappers.lambdaUpdateChain(getBaseMapper())
                    .set(UserAuthInfo::getIdCardFrontImg, idCardFrontImgUrl)
                    .set(UserAuthInfo::getIdCardBackImg, idCardBackImgUrl)
                    .set(UserAuthInfo::getIdCardAuditStatus, AuditStatus.AUDIT_WAIT)
                    .eq(UserAuthInfo::getUid, uid).update();
        } else {
            throw new UserAuthInfoEmptyException();
        }

//        UserAuthInfo userAuthInfo = new UserAuthInfo();
//        userAuthInfo.setUid(uid);
//        userAuthInfo.setIdCardFrontImg(idCardFrontImgUrl);
//        userAuthInfo.setIdCardBackImg(idCardBackImgUrl);
//
//        AuditResult auditResult = auditService.auditImage(uid, VerifyType.identify, idCardFrontImgUrl,
//                idCardBackImgUrl);
//        if (!auditResult.isWaiting()) { // 不是等待审核状态的，都更新一下
//            userAuthInfo.setIdCardAuditStatus(auditResult.getStatus());
//        }
//
//        int affectedRows = saveOrUpdateByUid(userAuthInfo);
//        return affectedRows == 1;
    }


    private int saveOrUpdateByUid(UserAuthInfo userAuthInfo) {
        Long count = ChainWrappers.queryChain(getBaseMapper()).eq("uid",
                userAuthInfo.getUid()).count();
        int affectedRows = 0;
        if (count == 0) {
            // insert
            affectedRows = getBaseMapper().insert(userAuthInfo);
        } else {
            // update
            UpdateWrapper<UserAuthInfo> updateWrapper = new UpdateWrapper<>();
            updateWrapper.eq("uid", userAuthInfo.getUid());
            userAuthInfo.setUid(null);
            affectedRows = getBaseMapper().update(userAuthInfo, updateWrapper);
        }
        return affectedRows;
    }


}
