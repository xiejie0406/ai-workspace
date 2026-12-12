package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.Excel;
import com.ruoyi.mixun.common.compatmodel.SuperEntityWithOperator;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * 用户登录记录对象 m_user_login_record
 *
 * @author ruoyi
 * @date 2021-08-06
 */
@Getter
@Setter
@ToString(callSuper = true)
@Accessors(chain = true)
@TableName(value = "m_user_login_record", autoResultMap = true)
public class UserLoginRecord extends SuperEntityWithOperator {

    private static final long serialVersionUID = 1L;

    @Excel(name = "APPID")
    private Long appInfoId;
    @Excel(name = "app版本")
    private String appVer;
    /**
     * uid
     */
    @Excel(name = "uid")
    private Long uid;
    @Excel(name = "性别")
    private String sex;
    /**
     * smid
     */
    @Excel(name = "smid")
    private String smid;
    /**
     * 设备信息串
     */
    @Excel(name = "设备信息串")
    private String device;
    @Excel(name = "手机品牌")
    private String brand;
    @Excel(name = "渠道")
    private String ch;
    /**
     * 最后登录时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Excel(name = "最后登录时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date lastLoginTime;
    /**
     * ip
     */
    @Excel(name = "ip")
    private String ip;
    @Excel(name = "rt_prov")
    private String rtProv;
    @Excel(name = "rt_city")
    private String rtCity;


}
