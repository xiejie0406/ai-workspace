package com.ruoyi.mixun.util;

import com.google.common.collect.Sets;

import java.util.Set;
import java.util.regex.Pattern;

public class UserInfoRegexUtil {

    //学历
    public final static Set<String> EDU_SET = Sets.newHashSet("小学", "初中", "高中", "大专", "本科", "硕士", "博士");
    //婚姻
    public final static Set<String> MARRY_SET = Sets.newHashSet("单身", "离异", "单亲");
    //身高正则表达式
    public static final String HEIGHT_REGEX = "^(1[5-9]\\d|200)$";
    //收入正则表达式(3000 ~ 59999)[+]
    public static final String INCOME_REGEX = "^([3-9]\\d{3}|[1-5]\\d{4})(\\+)?$";

    public static Boolean checkUserEdu(String edu) {
        return EDU_SET.contains(edu);
    }
    public static Boolean checkUserMarry(String marry) {
        return MARRY_SET.contains(marry);
    }
    public static Boolean checkUserHeight(String height) {
        return Pattern.matches(HEIGHT_REGEX, height);
    }
    public static Boolean checkUserIncome(String income) {
        return Pattern.matches(INCOME_REGEX, income);
    }


    public static void main(String args[]) {
        System.out.println(Pattern.matches(INCOME_REGEX, "3000"));
        System.out.println(Pattern.matches(INCOME_REGEX, "5000"));
        System.out.println(Pattern.matches(INCOME_REGEX, "10000"));
        System.out.println(Pattern.matches(INCOME_REGEX, "20000"));
        System.out.println(Pattern.matches(INCOME_REGEX, "30000"));
        System.out.println(Pattern.matches(INCOME_REGEX, "50000+"));
    }



}
