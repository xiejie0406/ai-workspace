package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.Excel;
import com.ruoyi.mixun.common.compatmodel.SuperEntityWithOperator;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

/**
 * 测试手机号对象 w_app_sms_test_mobile
 *
 * @author ruoyi
 * @date 2021-08-06
 */
@Getter
@Setter
@ToString(callSuper = true)
@Accessors(chain = true)
@TableName(value = "w_app_sms_test_mobile", autoResultMap = true)
public class AppSmsTestMobile extends SuperEntityWithOperator {

    private static final long serialVersionUID = 1L;

    /**
     * 手机号
     */
    @Excel(name = "手机号")
    private String mobile;


}
