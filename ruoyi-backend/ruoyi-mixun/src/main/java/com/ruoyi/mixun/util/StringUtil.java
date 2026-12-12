package com.ruoyi.mixun.util;

import org.apache.commons.lang3.StringUtils;

import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class StringUtil {

    public static String generateRandomNickname() {
        String prefix = "用户_";
        return prefix + randomString(16);
    }

    /**
     * 过滤特殊字符
     *
     * @param str
     */
    public static String stringFilter(String str) {
        String regEx = "[`@#$%^&*()+=|{}❤]";
        Pattern p = Pattern.compile(regEx);
        Matcher m = p.matcher(str);
        return m.replaceAll("").trim();
    }

    /**
     * 屏蔽手机号部分字符
     *
     * @param mobile
     * @return
     */
    public static String maskMobile(String mobile) {
        // 假定手机格式为 "1380013800" 或 "+8613800138000"
        if (StringUtils.isBlank(mobile)) {
            return "";
        }
        if (mobile.startsWith("+") && mobile.length() == 14) {
            return mobile.substring(0, 6) + "****" + mobile.substring(10);
        } else if (mobile.length() == 11) {
            return mobile.substring(0, 3) + "****" + mobile.substring(7);
        }
        return "";
    }

    /**
     * 产生指定长度的随机字符串
     *
     * @param length
     * @return
     */
    public static String randomString(int length) {
        String str = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        Random random = new Random();
        StringBuffer sb = new StringBuffer();
        for (int i = 0; i < length; i++) {
            int number = random.nextInt(62);
            sb.append(str.charAt(number));
        }
        return sb.toString();
    }

    /**
     * unicode转字符串
     *
     * @param str
     * @return
     */
    public static String unicodeToString(String str) {
        Pattern pattern = Pattern.compile("(\\\\u(\\p{XDigit}{4}))");
        Matcher matcher = pattern.matcher(str);
        char ch;
        while (matcher.find()) {
            ch = (char) Integer.parseInt(matcher.group(2), 16);
            str = str.replace(matcher.group(1), ch + "");
        }
        return str;
    }

    /**
     * 根据《中华人民共和国国家标准GB11643-1999》中有关公民身份号码的规定，公民身份号码是特征组合码，由十七位数字本体码和一位数字校验码组成。
     * 排列顺序从左至右依次为：六位数字地址码，八位数字出生日期码，三位数字顺序码和一位数字校验码。
     * 顺序码的奇数分给男性，偶数分给女性。校验码是根据前面十七位数字码，按照ISO 7064:1983.MOD 11-2校验码计算出来的检验码。
     *** 从身份证获取性别
     * @param idCardNo
     * @return
     */
    public static String getSexFromIdCardNo(String idCardNo) {
        if (StringUtils.isNotBlank(idCardNo)) {
            int length = idCardNo.length();
            if (length == 18) {
                return Integer.parseInt(idCardNo.substring(length - 2, length - 1)) % 2 == 0 ? "F" : "M";
            }
        }
        return null;
    }

}
