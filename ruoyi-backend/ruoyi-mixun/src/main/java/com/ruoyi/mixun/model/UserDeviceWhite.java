package com.ruoyi.mixun.model;

import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.mixun.Excel;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * 设备白名单对象 m_user_device_white
 *
 * @author ruoyi
 * @date 2022-05-31
 */
@Getter
@Setter
@ToString(callSuper = true)
@Accessors(chain = true)
@TableName("m_user_device_white")
public class UserDeviceWhite extends BaseEntity {

    private static final long serialVersionUID=1L;
    /** id */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 设备号 */
    @Excel(name = "设备号" )
    private String deviceId;


    /** 操作者id */
    @Excel(name = "操作者id" )
    private Long optId;

    /** 操作者名字 */
    @Excel(name = "操作者名字" )
    private String optName;

    /** 备注信息 */
    @Excel(name = "备注信息" )
    private String remark;


}
