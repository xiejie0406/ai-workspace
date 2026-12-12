package com.ruoyi.mixun.util.yidun.result.idcard;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@NoArgsConstructor
@ToString
public class Result {
    private Integer status;
    private String taskId;
    private Integer reasonType;
}
