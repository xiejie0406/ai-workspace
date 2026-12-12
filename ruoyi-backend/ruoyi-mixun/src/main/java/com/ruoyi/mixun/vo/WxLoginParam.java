package com.ruoyi.mixun.vo;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class WxLoginParam implements Serializable {

    private static final long serialVersionUID = -6638061688111713253L;
    private String wxAuthCode;
    private Long inviterUid;

}
