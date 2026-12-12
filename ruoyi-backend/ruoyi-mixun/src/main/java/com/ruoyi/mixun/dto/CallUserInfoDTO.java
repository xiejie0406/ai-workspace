package com.ruoyi.mixun.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class CallUserInfoDTO implements Serializable {
    private static final long serialVersionUID = -6712346827530356247L;

    private String rtProv;
    private String rtCity;
    private Integer intimacy;
    private Boolean myFollow;
    private Boolean followMe;
    //爱心等级
    private Integer loveLevel;
    //当前等级的钻石数
    private Integer curDiamond;
    private String birthday;
    private String signature;
    private String marry;

}
