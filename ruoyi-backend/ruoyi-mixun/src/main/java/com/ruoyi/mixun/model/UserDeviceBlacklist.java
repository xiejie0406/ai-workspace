package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.Excel;
import com.ruoyi.mixun.common.compatmodel.SuperEntityWithOperator;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

/**
 * 设备黑名单对象 m_user_device_blacklist
 *
 * @author ruoyi
 * @date 2021-08-06
 */
@Getter
@Setter
@ToString(callSuper = true)
@Accessors(chain = true)
@TableName(value = "m_user_device_blacklist", autoResultMap = true)
public class UserDeviceBlacklist extends SuperEntityWithOperator {

    private static final long serialVersionUID=1L;

    /** 设备id */
    @Excel(name = "设备id" )
    private String smid;
    /** uid */
    @Excel(name = "uid" )
    private Long uid;


}
