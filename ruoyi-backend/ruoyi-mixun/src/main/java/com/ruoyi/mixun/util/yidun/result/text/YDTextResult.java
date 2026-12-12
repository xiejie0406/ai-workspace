
package com.ruoyi.mixun.util.yidun.result.text;

import com.google.common.collect.Maps;

import java.util.Map;

public class YDTextResult {

    public static Map<Integer, String> labelMap = Maps.newHashMap();

    static {
        // 100：色情，200：广告，300：暴恐，400：违禁，500：涉政，600：谩骂，700：灌水，900：其他
        labelMap.put(100, "色情");
        labelMap.put(200, "广告");
        labelMap.put(300, "暴恐");
        labelMap.put(400, "违禁");
        labelMap.put(500, "涉政");
        labelMap.put(600, "谩骂");
        labelMap.put(700, "灌水");
        labelMap.put(900, "其他");
    }

    private Integer code;
    private String msg;
    private Result result;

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

    public Result getResult() {
        return result;
    }

    public void setResult(Result result) {
        this.result = result;
    }

}
