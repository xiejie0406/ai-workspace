package com.ruoyi.mixun.util.sms;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.AppSmsTestMobile;

import java.util.Set;

public interface AppSmsTestMobileService extends IService<AppSmsTestMobile> {
    Boolean isFixedSmsCodeMobile(String mobile);

    Set<String> listFixedSmsCodeMobiles();
}
