package com.ruoyi.medical.legacy.system.util;

import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.medical.app.MedicalPatientService;

/** 旧业务隐式所有者由若依会话显式映射，禁止把平台ID当作旧医疗ID。 */
public final class BaseContext {
    private BaseContext() { }
    public static Long getCurrentId() { return SpringUtils.getBean(MedicalPatientService.class).legacyUserId(); }
}
