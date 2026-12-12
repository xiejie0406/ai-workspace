package com.ruoyi.mixun.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * 测试手机号对象 w_app_sms_test_mobile
 *
 * @author ruoyi
 * @date 2021-08-06
 */
@Data
@NoArgsConstructor
@ToString
public class SmsTestMobileDTO {
        private Long id;
        @ApiModelProperty(value = "手机号" )
        private String mobile;

}
