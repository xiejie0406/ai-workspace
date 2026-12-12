package com.ruoyi.mixun.common.constant;

import cn.hutool.core.util.NumberUtil;
import com.google.common.collect.Lists;

import java.util.List;

/**
 * 用户ID相关配置规则
 */
public class UidConfig {

    /**
     * 当前项目用户注册融云账户前缀
     */
    public static final String RONGCLOUD_UID_PREFIX = "mgc_b_";

    /**
     * 当前项目编号
     */
    public static final Integer BID = 3;

    /**
     * 当前项目uid最小值，>=20亿
     */
    public static final Long UID_MIN = 2000000000L;

    /**
     * 当前项目uid最大值，<40亿
     */
    public static final Long UID_MAX = 3999999999L;

    /**
     * 判断用户是否为自己项目注册的用户
     */
    public static boolean isSelfUser(Long uid) {
        if (uid >= UID_MIN && uid <= UID_MAX) {
            return true;
        }
        return false;
    }

    /**
     * 判断用户是否为自己项目注册的用户, uid带前缀mgc_b_
     */
    public static boolean isSelfUserByPrefix(String rongCloudUid) {
        if (rongCloudUid.startsWith(RONGCLOUD_UID_PREFIX)) {
            return true;
        }

        return false;
    }

    /**
     * 当前项目用户注册融云账户id
     */
    public static String genRongCloudUid(String uid) {
        String rongcloudUid = uid;
        if (NumberUtil.isNumber(uid) && isSelfUser(Long.valueOf(uid))) {
            rongcloudUid = RONGCLOUD_UID_PREFIX + uid;
        }
        return rongcloudUid;
    }

    /**
     * 转换为融云用户ID
     *
     * @param uidArry
     * @return
     */
    public static String[] genRongCloudUidList(String[] uidArry) {
        List<String> uidList = Lists.newArrayList();
        for (String uid : uidArry) {
            if (NumberUtil.isNumber(uid) && isSelfUser(Long.valueOf(uid))) {
                uidList.add(genRongCloudUid(uid));
            } else {
                uidList.add(uid);
            }
        }

        return uidList.toArray(new String[]{});
    }

}
