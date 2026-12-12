package com.ruoyi.mixun.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.Date;

/**
 * 用户设备对象 m_user_login_record
 *
 * @author ruoyi
 * @date 2021-08-06
 */
@Data
@NoArgsConstructor
@ToString
public class UserDeviceInfoDTO {
        private Long id;
        @ApiModelProperty(value = "uid" )
        private Long uid;
        @ApiModelProperty(value = "smid" )
        private String smid;
        @ApiModelProperty(value = "设备信息串" )
        private String device;
        @ApiModelProperty(value = "最后登录时间" )
        private Date lastLoginTime;
        @ApiModelProperty(value = "ip" )
        private String ip;

}
