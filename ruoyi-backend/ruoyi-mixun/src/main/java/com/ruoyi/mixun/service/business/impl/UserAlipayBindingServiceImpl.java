package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.toolkit.ChainWrappers;
import com.ruoyi.mixun.model.UserAlipayBinding;
import com.ruoyi.mixun.model.UserAuthInfo;
import com.ruoyi.mixun.dto.business.UserAlipayBindingDTO;
import com.ruoyi.mixun.mapper.UserAlipayBindingMapper;
import com.ruoyi.mixun.service.business.UserAlipayBindingService;
import com.ruoyi.mixun.service.business.UserAuthInfoService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.UserAlipayBindingServiceImpl")
@Slf4j
public class UserAlipayBindingServiceImpl implements UserAlipayBindingService {
    @Autowired
    private UserAlipayBindingMapper userAlipayBindingMapper;
    @Autowired
    private UserAuthInfoService userAuthInfoService;


    @Override
    public UserAlipayBindingDTO getBinding(Long uid) {
        UserAlipayBindingDTO userAlipayBindingDTO = new UserAlipayBindingDTO();

        UserAuthInfo userAuthInfo = userAuthInfoService.getUserAuthInfo(uid);
        if (userAuthInfo != null && StringUtils.isNotBlank(userAuthInfo.getRealName())) {
            userAlipayBindingDTO.setRealName(userAuthInfo.getRealName());
        }

        UserAlipayBinding userAlipayBinding = ChainWrappers.lambdaQueryChain(userAlipayBindingMapper)
                .eq(UserAlipayBinding::getUid, uid)
                .oneOpt()
                .orElse(null);
        if (userAlipayBinding != null && StringUtils.isNotBlank(userAlipayBinding.getAlipayAccount())) {
            userAlipayBindingDTO.setAlipayAccount(userAlipayBinding.getAlipayAccount());
        }

        return userAlipayBindingDTO;
    }


    @Override
    public UserAlipayBinding getByUid(Long uid) {
        UserAlipayBinding userAlipayBinding = ChainWrappers.lambdaQueryChain(userAlipayBindingMapper)
                .eq(UserAlipayBinding::getUid, uid)
                .oneOpt()
                .orElse(null);
        return userAlipayBinding;
    }

    @Override
    public Boolean bind(Long uid, String alipayAccount, String realName) {
        if (StringUtils.isNotBlank(alipayAccount)) {
            alipayAccount = alipayAccount.trim();
        }
        UserAlipayBinding userAlipayBinding = ChainWrappers.lambdaQueryChain(userAlipayBindingMapper)
                .eq(UserAlipayBinding::getUid, uid)
                .oneOpt()
                .orElse(null);
        Date now = new Date();
        if (userAlipayBinding == null) {
            if (log.isInfoEnabled()) {
                log.info("用户 {} - 绑定支付宝账号: {}", uid, alipayAccount);
            }
            userAlipayBinding = new UserAlipayBinding();
            userAlipayBinding.setUid(uid);
            userAlipayBinding.setAlipayAccount(alipayAccount);
            userAlipayBinding.setRealName(realName);
            userAlipayBinding.setCreateTime(now);
            userAlipayBinding.setUpdateTime(now);
            return userAlipayBindingMapper.insert(userAlipayBinding) == 1;
        } else {
            if (log.isInfoEnabled()) {
                log.info("用户 {} - 更新支付宝绑定: {}", uid, alipayAccount);
            }
            userAlipayBinding.setAlipayAccount(alipayAccount);
            userAlipayBinding.setRealName(realName);
            userAlipayBinding.setUpdateTime(now);
            return userAlipayBindingMapper.updateById(userAlipayBinding) == 1;
        }
    }

}
