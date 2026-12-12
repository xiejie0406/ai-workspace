package com.ruoyi.mixun.feignclient.param;

import com.ruoyi.mixun.common.constant.UidConfig;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
public class CustomUserListParam implements Serializable {

    private Integer myBid = UidConfig.BID; // 1-在一起，2-卓勤项目app，3-浩天项目app，根据bid区分推荐逻辑


}
