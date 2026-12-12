package com.ruoyi.mixun.util.yidun.result.idcard;

import com.google.common.collect.ImmutableMap;

public class ReasonTypes {

    private static final ImmutableMap<Integer, String> REASON_TYPES = new ImmutableMap.Builder<Integer, String>()
            .put(1, "认证通过")
            .put(2, "输入姓名和身份证号不一致")
            .put(3, "查无此身份证")
            .put(5, "身份证轮廓不完整")
            .put(6, "非身份证照片/检测不到身份证信息/图片解析失败")
            .put(7, "结果获取失败")
            .build();

    public static String getReason(Integer reasonType) {
        return REASON_TYPES.getOrDefault(reasonType, "未知错误");
    }

}
