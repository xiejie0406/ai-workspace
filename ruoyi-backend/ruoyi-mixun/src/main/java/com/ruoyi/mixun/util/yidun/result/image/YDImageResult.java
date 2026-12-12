
package com.ruoyi.mixun.util.yidun.result.image;

import com.google.common.collect.Maps;

import java.util.List;
import java.util.Map;

public class YDImageResult {

    public static Map<Integer, String> labelMap = Maps.newHashMap();

    static {
        labelMap.put(100, "色情");
        labelMap.put(110, "性感低俗");
        labelMap.put(200, "广告");
        labelMap.put(210, "二维码");
        labelMap.put(300, "暴恐");
        labelMap.put(400, "违禁");
        labelMap.put(500, "涉政");
        labelMap.put(900, "其他");
    }


    private Integer code;
    private String msg;
    private List<Result> result;

    public Integer getCode() {
        return code;
    }

    public void setCode(Integer code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public List<Result> getResult() {
        return result;
    }

    public void setResult(List<Result> result) {
        this.result = result;
    }

}
