package com.ruoyi.mixun.util.sms.impl;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.model.AppSmsTestMobile;
import com.ruoyi.mixun.mapper.AppSmsTestMobileMapper;
import com.ruoyi.mixun.util.sms.AppSmsTestMobileService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.util.sms.impl.AppSmsTestMobileServiceImpl")
@Slf4j
public class AppSmsTestMobileServiceImpl extends ServiceImpl<AppSmsTestMobileMapper, AppSmsTestMobile> implements AppSmsTestMobileService {
    @Override
    public Boolean isFixedSmsCodeMobile(String mobile) {
        if (StringUtils.isBlank(mobile)) {
            throw new CustomException("手机号为空，无法获取验证码");
        }

        QueryWrapper<AppSmsTestMobile> wrapper = Wrappers.query();
        wrapper.eq("mobile", mobile);
        return count(wrapper) > 0;
    }

    @Override
    public Set<String> listFixedSmsCodeMobiles() {
        List<AppSmsTestMobile> fixedSmsCodeMobileList = list();
        if (CollectionUtils.isEmpty(fixedSmsCodeMobileList)) {
            return Collections.emptySet();
        }
        return fixedSmsCodeMobileList.stream().map(AppSmsTestMobile::getMobile).collect(Collectors.toSet());
    }
}
