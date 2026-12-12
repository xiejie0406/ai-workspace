package com.ruoyi.util.alipay;

public class PrintCurrentTimestamp {

    public static void main(String[] args) {
        long max = System.currentTimeMillis(); // 获取当前时间戳
        System.out.println("当前时间戳为: " + max); // 打印时间戳
    }
}