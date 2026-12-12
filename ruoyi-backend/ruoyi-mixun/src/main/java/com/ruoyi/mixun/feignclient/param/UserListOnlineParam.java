package com.ruoyi.mixun.feignclient.param;

import com.ruoyi.mixun.common.constant.UidConfig;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

@Data
@NoArgsConstructor
public class UserListOnlineParam implements Serializable {

    private Long uid;
    private Integer bid = UidConfig.BID; // 1-在一起，2-卓勤项目app，3-浩天项目app，根据bid区分推荐逻辑
    private Integer size; // 获取个数
    private List<Long> excludeUidList; // 排除的女用户ID列表

}
