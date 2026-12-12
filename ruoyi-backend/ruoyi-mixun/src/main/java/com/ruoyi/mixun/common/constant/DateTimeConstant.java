/*
 *
 *  * Copyright (C),  若依
 *  * Author:   zhangruiqun@yuliao520.cn
 *  * Description:
 *  * History:
 *  * <author>      <time>      <version>    <desc>
 *  * 修改人姓名    修改时间    版本号       描述
 *
 */
package com.ruoyi.mixun.common.constant;


import com.ruoyi.mixun.common.utils.TimeUtil;

import java.time.format.DateTimeFormatter;

/**
 * 日期常量
 *
 * @author zhangruiqun@yuliao520.cn
 * @see [相关类/方法]（可选）
 * @since [产品 /模块版本] （可选）
 */
public interface DateTimeConstant {
    /**
     * yyyy-MM-dd HH:mm:ss.
     */
    String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";
    /**
     * yyyy-MM-dd HH.
     */
    String DATE_HOURLY_PATTERN = "yyyy-MM-dd HH";
    /**
     * yyyy-MM-dd.
     */
    String DATE_PATTERN = "yyyy-MM-dd";
    /**
     * yyyy/MM/dd.
     */
    String DATE_PATH_PATTERN = "yyyy/MM/dd";
    /**
     * yyyy-MM.
     */
    String MONTH_PATTERN = "yyyy-MM";
    /**
     * HH:mm:ss.
     */
    String TIME_PATTERN = "HH:mm:ss";

    /**
     * yyyyMMdd.
     */
    String DAY_PATTERN = "yyyyMMdd";

    String DAY_TIME_PATTERN = "yyyyMMddHHmmss";

    /**
     * yyyy-MM-dd HH:mm:ss.
     */
    DateTimeFormatter DATE_TIME_DTF = TimeUtil.getFormatter(DATE_TIME_PATTERN);
    /**
     * yyyy-MM-dd HH.
     */
    DateTimeFormatter DATE_HOURLY_DTF = TimeUtil.getFormatter(DATE_HOURLY_PATTERN);
    /**
     * yyyy-MM-dd.
     */
    DateTimeFormatter DATE_DTF = TimeUtil.getFormatter(DATE_PATTERN);
    /**
     * yyyy-MM.
     */
    DateTimeFormatter MONTH_DTF = TimeUtil.getFormatter(MONTH_PATTERN);
    /**
     * HH:mm:ss.
     */
    DateTimeFormatter TIME_DTF = TimeUtil.getFormatter(TIME_PATTERN);

    /**
     * The constant DAY_OF_WEEK.
     */
    String[] DAY_OF_WEEK = new String[]{"周一", "周二", "周三", "周四", "周五", "周六", "周日"};
}
