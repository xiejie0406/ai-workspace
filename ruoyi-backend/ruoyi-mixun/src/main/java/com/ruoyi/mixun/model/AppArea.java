package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.Excel;
import com.ruoyi.mixun.common.compatmodel.SuperEntityWithOperator;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

/**
 * 省市区街道对象 m_app_area
 *
 * @author ruoyi
 * @date 2022-05-13
 */
@Getter
@Setter
@ToString(callSuper = true)
@Accessors(chain = true)
@TableName(value = "m_app_area", autoResultMap = true)
public class AppArea extends SuperEntityWithOperator {

    private static final long serialVersionUID = 1L;

    /**
     * 省
     */
    @Excel(name = "省")
    private String province;
    /**
     * 市
     */
    @Excel(name = "市")
    private String city;
    /**
     * 区
     */
    @Excel(name = "区")
    private String area;
    /**
     * 街道
     */
    @Excel(name = "街道")
    private String street;


}
