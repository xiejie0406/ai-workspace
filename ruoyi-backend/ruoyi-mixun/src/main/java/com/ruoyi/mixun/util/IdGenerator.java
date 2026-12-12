package com.ruoyi.mixun.util;

import org.apache.commons.lang3.RandomUtils;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class IdGenerator {

    private static DateTimeFormatter formatter = DateTimeFormatter
            .ofPattern("yyyyMMddHHmmssSSS")
            .withLocale(Locale.CHINA)
            .withZone(ZoneId.systemDefault());

    private static final String ID_PATTERN = "%s-%s-%d";

    public static String generate(String prefix) {
        return String.format(ID_PATTERN, prefix, formatter.format(LocalDateTime.now()),
                RandomUtils.nextInt(100000, 1000000));
    }

//    public static void main(String[] args) {
//        // 测试生成几个ID
//        String prefix1 = "test1";
//        String prefix2 = "test2";
//
//        for (int i = 0; i < 5; i++) {
//            System.out.println(generate(prefix1));
//            System.out.println(generate(prefix2));
//        }
//    }

}
