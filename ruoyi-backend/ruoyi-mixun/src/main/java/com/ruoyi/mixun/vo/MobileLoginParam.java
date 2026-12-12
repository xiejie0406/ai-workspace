package com.ruoyi.mixun.vo;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class MobileLoginParam implements Serializable {

    private static final long serialVersionUID = -797373497400755175L;
    private String mobile;
    private String email;
    private String smsCode;
    private Long inviterUid;
    private String registerId;

}
