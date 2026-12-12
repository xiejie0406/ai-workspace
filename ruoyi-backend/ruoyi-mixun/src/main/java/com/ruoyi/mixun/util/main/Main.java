package com.ruoyi.mixun.util.main;

import com.alibaba.fastjson.JSON;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        String str = "[3, 4]";
        List<Integer> list = JSON.parseArray(str, Integer.class);
        System.out.println(list); // 输出: [3, 4]
    }
}
