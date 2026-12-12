package com.ruoyi.mixun.feignclient.param;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
public class UserListParam implements Serializable {

    private Long myUid;
    private Integer myBid = 2; // 1-在一起，2-卓勤项目app，3-浩天项目app，根据bid区分推荐逻辑
    private Integer page;
    private Integer size;

}
