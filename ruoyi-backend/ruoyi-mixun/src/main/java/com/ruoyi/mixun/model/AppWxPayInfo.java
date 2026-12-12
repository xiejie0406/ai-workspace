package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.Excel;
import com.ruoyi.mixun.common.compatmodel.SuperEntityWithOperator;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

/**
 * app应用相关信息对象 m_app_wx_pay_info
 *
 * @author ruoyi
 * @date 2021-08-05
 */
@Getter
@Setter
@ToString(callSuper = true)
@Accessors(chain = true)
@TableName(value = "m_app_wx_pay_info", autoResultMap = true)
public class AppWxPayInfo extends SuperEntityWithOperator {

    private static final long serialVersionUID=1L;

    /** 应用ID */
    @Excel(name = "应用ID" )
    private String appId;
    /** 商户号 */
    @Excel(name = "商户号" )
    private String mchId;
    /** 密钥 */
    @Excel(name = "密钥" )
    private String mchKey;
    /** 加密算法 */
    @Excel(name = "加密算法" )
    private String signType;
    /** key路径 */
    @Excel(name = "key路径" )
    private String keyPath;
    /** 子APPID */
    @Excel(name = "子APPID" )
    private String subAppId;
    /** 子商户号 */
    @Excel(name = "子商户号" )
    private String subMchId;
    /** 状态 */
    @Excel(name = "状态" )
    private Integer status;


}
