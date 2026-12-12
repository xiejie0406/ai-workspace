package com.ruoyi.mixun.util;


import org.apache.commons.lang3.StringUtils;

/**
 * @Description
 *
 * @Date: 2021/9/30 11:16
 */
public class RedisJoinUtils {

    private RedisJoinUtils(){}

    private static final Byte POINT = ':';

    public static String joinKey(String prefix,String ... str){
        StringBuilder sb = new StringBuilder(100);
        sb.append(prefix);
        if (POINT == prefix.charAt(prefix.length()-1)){
            sb.append(str[0]);
            for (int i = 1; i < str.length; i++) {
                if (StringUtils.isEmpty(str[i])){
                    continue;
                }
                sb.append(":").append(str[i]);
            }

        }else{
            for (String s : str) {
                if (StringUtils.isEmpty(s)){
                    continue;
                }
                sb.append(":").append(s);
            }
        }
        return sb.toString();
    }

}
