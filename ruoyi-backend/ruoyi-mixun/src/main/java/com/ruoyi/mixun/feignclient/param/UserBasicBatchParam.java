package com.ruoyi.mixun.feignclient.param;

import com.ruoyi.mixun.common.constant.UidConfig;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

@Data
@NoArgsConstructor
public class UserBasicBatchParam implements Serializable {

    private Long myUid;
    private Integer myBid = UidConfig.BID; // 1-在一起，2-卓勤项目app，3-浩天项目app，根据bid区分推荐逻辑
    private List<Long> uidList; // ID列表

}
