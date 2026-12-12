package com.ruoyi.mixun.common.constant;

/**
 * 系统用到的redis key集合
 * 命名规则：项目:分类(功能):类型:key
 * 比如：meet_chat_service:userList:online:male
 */
public class RedisKeys {

    //当前项目
    private static final String PROJECT_PREFIX =  "mixun-api";
    //聊天项目
    private static final String PROJECT_NETTY_PREFIX =  "netty-chat";

    //用户列表模块
    public static final String BUSINESS_MODULE_USER_LIST = PROJECT_NETTY_PREFIX + ":userList";


    //短信相关
    /**短信相关**/
    public static final String SMS_CODE_PREFIX = PROJECT_PREFIX + ":sms_code:";

    //字典相关
    /**APP字典缓存**/
    public static final String APP_DICTIONARY = PROJECT_PREFIX + ":dict:app_dictionary";
    public static final String APP_MSG_SENSITIVE_TXT = PROJECT_PREFIX + ":msg:msg_sensitive_txt";


    //会员相关
    /**用户token，缓存前缀**/
    public static final String LOGIN_TOKEN_PREFIX = PROJECT_PREFIX + ":user:login_token:";
    public static final String USER_ONLINE_PREFIX = PROJECT_PREFIX + ":chat_circle:online:alluser";
    /**用户uid，缓存前缀**/
    public static final String LOGIN_UID_PREFIX = PROJECT_PREFIX + ":user:login_uid:";
    /**微信登录在redis中的前缀**/
    public static final String WX_LOGIN_CACHE_MAP = PROJECT_PREFIX + ":user:wx_login:authCode";
    public static final String TIKTOK_MINI_APP_ACCESS_TOKEN = "miniapp:tiktok:access_token:";
    /**用户经纬度**/
    public static final String USER_LONGLATITUDE_MAP = PROJECT_PREFIX + ":user:longLatitude";
    /**用户定位区域数和人数map**/
    public static final String USER_POSITION_AREA_CODE_MAP = PROJECT_PREFIX + ":user:positionAreaUid";

    //分布式锁相关
    /**分布式锁前缀**/
    public static final String LOCK_PREFIX = PROJECT_PREFIX + ":lock:";
    /**
     * 微信登录authcode重复锁
     */
    public static final String R1_WX_LOGIN_LOCK = LOCK_PREFIX + "wxlogin:";

    /**
     * 密询号登录authcode重复锁
     */
    public static final String MIXUN_PASSWORD_LOGIN_LOCK = LOCK_PREFIX + "mixun_login:";
    /**微信登录分布式锁**/
    public static final String WX_LOGIN_LOCK = LOCK_PREFIX + ":wx_login_lock:";
    /**用户账户锁, 后拼uid*/
    public static final String USER_BALANCE_LOCK_PREFIX = LOCK_PREFIX + "balance_";
    /**用户领取红包锁, 后拼uid*/
    public static final String USER_RED_PACK_GET_LOCK_PREFIX = LOCK_PREFIX + "redPackGet_";
    /**用户查看用户锁, 后拼uid*/
    public static final String USER_LOOK_LOCK_PREFIX = LOCK_PREFIX + "lookUser_";

    public static final String WEIXIN_ACCESS_TOKEN_PREFIX = PROJECT_PREFIX + ":weixin:access_token:";
    /**
     * 抖音登录code重复锁
     */
    public static final String R1_TIKTOK_LOGIN_LOCK = LOCK_PREFIX + "ttlogin:";

    /**
     * 抖音api调用凭证（access_token)
     */
    public static final String R1_TIKTOK_ACCESS_TOKEN = PROJECT_PREFIX + "tiktok:access_token:";

    //聊天相关
    public static final String CIRCLE_ID_USER_ID_MAP = BUSINESS_MODULE_USER_LIST + ":circleId_uid";
    public static final String CIRCLE_ID_USER_ID_BY_TAG_MAP = BUSINESS_MODULE_USER_LIST + ":circleId_uid_tag:";

    public static final String GROUP_ID_USER_ID_MAP = BUSINESS_MODULE_USER_LIST + ":groupId_uid";
    public static final String NEARBY_ID_USER_ID_MAP = BUSINESS_MODULE_USER_LIST + ":nearbyId_uid";

    /**
     * 用户在线相关
     */
    public static final String USER_ONLINE_ZSET = BUSINESS_MODULE_USER_LIST + ":online";

    /**
     * 热搜榜相关
     */
    public static final String HOT_SEARCH_ZSET = PROJECT_PREFIX + ":hotSearchContent";
    /**
     * 用户每天活跃相关
     */
    public static final String ACTIVE_EVERY_DAY = PROJECT_PREFIX + ":activeEveryDay";

    /**
     * 用户每天活跃相关
     */
    public static final String FOLLOW_PREFIX = PROJECT_PREFIX + ":follows:";
    public static final String FAN_PREFIX = PROJECT_PREFIX + ":fans:";
    /**
     * 说说相关
     */
    public static final String NEARBY_TALK_PAGE_MAP = PROJECT_PREFIX + ":nearby_talk";

    public static final String NEARBY_TALK_FEED_KEY = PROJECT_PREFIX + ":feed_nearby_talk:";
    /**
     * 消费金额相关
     */
    public static final String AMOUNT_CONSUMPTION = PROJECT_PREFIX + ":amount_consumption:";
}
