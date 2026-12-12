package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModel;
import lombok.*;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

import java.util.Date;

/**
 *
 *
 * @author ruoyi
 * @date 2023-08-06
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_app_start_log")
@ApiModel(value = "AppStartLog对象", description = "app启动记录")
public class AppStartLog extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** uid */
    @Excel(name = "uid")
    private Long uid;

    /** appid */
    @Excel(name = "appid")
    private String appId;

    /** 小程序类型 */
    @Excel(name = "小程序类型")
    private Integer platType;

    /** 渠道code */
    @Excel(name = "渠道code")
    private String ch;

    /** 应用版本号 */
    @Excel(name = "应用版本号")
    private String ver;

    /** 设备类型 */
    @Excel(name = "设备类型")
    private Integer deviceType;

    /** 设备id */
    @Excel(name = "设备id")
    private String deviceId;

    /** 安卓id */
    @Excel(name = "安卓id")
    private String androidId;

    /** imei */
    @Excel(name = "imei")
    private String imei;

    /** oaid */
    @Excel(name = "oaid")
    private String oaid;

    /** mac */
    @Excel(name = "mac")
    private String mac;

    /** 手机品牌 */
    @Excel(name = "手机品牌")
    private String brand;

    /** 手机型号 */
    @Excel(name = "手机型号")
    private String model;

    /** 应用包名 */
    @Excel(name = "应用包名")
    private String pkg;

    /** smid */
    @Excel(name = "smid")
    private String smid;

    /** ip */
    @Excel(name = "ip")
    private String ip;

    /** 时间 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "时间", width = 30, dateFormat = "yyyy-MM-dd")
    private Date time;

}
