package com.ruoyi.mixun.chat.constant;

public class RedisKeys {

    public static final String PROJECT_PREFIX = "netty-chat";


    public static final String BUSINESS_MODULE = PROJECT_PREFIX + ":userList";


    public static final String USER_ONLINE_ZSET = BUSINESS_MODULE + ":online";
    public static final String USER_CHANNEL_USER_MAP = BUSINESS_MODULE + ":channelId_uid";
    public static final String USER_ID_CHANNEL_ID_MAP = BUSINESS_MODULE + ":uid_channelId";
    public static final String CIRCLE_ID_USER_ID_MAP = BUSINESS_MODULE + ":circleId_uid";
    public static final String NEARBY_ID_USER_ID_MAP = BUSINESS_MODULE + ":nearbyId_uid";
    public static final String GROUP_ID_USER_ID_MAP = BUSINESS_MODULE + ":groupId_uid";

    /**群聊消息**/
    public static final String GROUP_ID_MSG_MAP = BUSINESS_MODULE + ":groupId_msg_uid";
    public static final String GROUP_UNREAD_COUNT_KEY  = BUSINESS_MODULE + ":groupId_uid_unread_count";

    //分布式锁相关
    /**分布式锁前缀**/
    public static final String LOCK_PREFIX = PROJECT_PREFIX + ":lock:";

    /**用户私聊用户锁, 后拼uid*/
    public static final String USER_PRIVATE_LOCK_PREFIX = LOCK_PREFIX + "privateUser_";


}
