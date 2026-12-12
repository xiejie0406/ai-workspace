package com.ruoyi.mixun.util.yidun.result.idcard;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@NoArgsConstructor
@ToString
public class YDIdCardCheckResult {
    private Integer code;
    private String msg;
    private Result result;
}
