package com.ruoyi.mixun.vo;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
public class JiGuangLoginParam implements Serializable {
    private static final long serialVersionUID = 8980185016127984845L;
    private String loginToken;
    private String registerId;
    private Long inviterUid;
}
