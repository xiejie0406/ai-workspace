package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.Excel;
import com.ruoyi.mixun.common.compatmodel.SuperEntityWithOperator;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

/**
 * 平台字典配置对象 m_app_dictionary
 *
 * @author ruoyi
 * @date 2021-08-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@Accessors(chain = true)
@TableName(value = "w_app_dictionary", autoResultMap = true)
public class AppDictionary extends SuperEntityWithOperator {
    private static final long serialVersionUID = 1L;

    /**
     * 分组
     */
    @Excel(name = "分组")
    private String itemGroup;

    /**
     * key
     */
    @Excel(name = "key")
    private String itemKey;

    /**
     * value
     */
    @Excel(name = "value")
    private String itemValue;

    /**
     * 描述
     */
    @Excel(name = "描述")
    private String itemDesc;

    /**
     * 类型：1-下发APP参数，2-后端参数
     */
    @Excel(name = "类型")
    private Integer type;



    public static String getAppDictKey(String itemGroup, String itemKey) {
        return itemGroup + "_" + itemKey;
    }


}
