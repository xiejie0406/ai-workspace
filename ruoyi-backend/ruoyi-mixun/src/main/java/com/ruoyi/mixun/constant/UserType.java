package com.ruoyi.mixun.constant;

import org.apache.commons.lang3.StringUtils;

/**
 * 用户类型
 *
 * @author junjay
 */
public class UserType {

    /**
     * 普通用户
     */
    public static final int NORMAL = 1;

    /**
     * 内部用户
     */
    public static final int INTERNAL = 2;

    /**
     * 机器人
     */
    public static final int ROBOT = 3;

    public static int getUserTypeByVer(String ver) {
        if (StringUtils.isNotEmpty(ver) && ver.endsWith("a")) {
            return UserType.ROBOT;
        }
        return UserType.NORMAL;
    }

}
