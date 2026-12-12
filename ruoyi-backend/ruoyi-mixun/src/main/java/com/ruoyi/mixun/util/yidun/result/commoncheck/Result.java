package com.ruoyi.mixun.util.yidun.result.commoncheck;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class Result {
    /**
     * 检测结果：0 正常(放行)，10 正常（观察），20 致命（拦截）
     */
    private Long action;
    private String taskId;
    private List<HitInfo> hitInfos;

}
