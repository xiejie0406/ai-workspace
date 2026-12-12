package com.ruoyi.mixun.util.jiguang;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
public class JiGuangVerifyResult implements Serializable {
    private Long id;
    private Integer code;
    private String content;
    private String exID;
    private String phone;

    public boolean isSuccess() {
        return code == 8000;
    }
}
